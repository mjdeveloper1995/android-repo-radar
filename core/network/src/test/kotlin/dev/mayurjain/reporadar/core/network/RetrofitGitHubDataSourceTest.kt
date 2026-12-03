package dev.mayurjain.reporadar.core.network

import dev.mayurjain.reporadar.core.model.RadarError
import dev.mayurjain.reporadar.core.network.di.NetworkModule
import dev.mayurjain.reporadar.core.network.di.createGitHubApi
import dev.mayurjain.reporadar.core.network.di.gitHubHeaders
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import java.time.Instant

class RetrofitGitHubDataSourceTest {

    private val server = MockWebServer()
    private lateinit var dataSource: GitHubDataSource

    @Before fun setUp() {
        server.start()
        val client = OkHttpClient.Builder().addInterceptor(gitHubHeaders("", apiHost = server.hostName)).build()
        dataSource = RetrofitGitHubDataSource(createGitHubApi(server.url("/"), client, NetworkModule.json()))
    }

    @After fun tearDown() = server.close()

    private fun fixture(name: String) = javaClass.classLoader!!.getResource(name)!!.readText()

    private fun enqueue(code: Int = 200, body: String = "", vararg headers: Pair<String, String>) {
        val builder = MockResponse.Builder().code(code).body(body)
        headers.forEach { (k, v) -> builder.addHeader(k, v) }
        server.enqueue(builder.build())
    }

    @Test fun `search maps GitHub JSON to repos and sends the right query`() = runTest {
        enqueue(body = fixture("search_page.json"))

        val page = dataSource.search("jetpack compose", sort = "stars", page = 2, perPage = 30)

        assertEquals(63_256, page.totalCount)
        assertEquals(3, page.repos.size)
        val first = page.repos.first()
        assertEquals("NativeScript/NativeScript", first.fullName)
        assertEquals("NativeScript", first.ownerLogin)
        assertTrue(first.stars > 20_000)

        val request = server.takeRequest()
        assertEquals("/search/repositories", request.url.encodedPath)
        assertEquals("jetpack compose", request.url.queryParameter("q"))
        assertEquals("stars", request.url.queryParameter("sort"))
        assertEquals("2", request.url.queryParameter("page"))
        assertEquals("application/vnd.github+json", request.headers["Accept"])
        assertEquals("2022-11-28", request.headers["X-GitHub-Api-Version"])
        assertNull("No token configured, so no auth header", request.headers["Authorization"])
    }

    @Test fun `NOASSERTION licenses are hidden and blank descriptions become null`() = runTest {
        enqueue(body = """{"id":1,"full_name":"a/b","owner":{"login":"a","avatar_url":"u"},"description":"  ",
            "license":{"spdx_id":"NOASSERTION","name":"Other"},"html_url":"https://github.com/a/b"}""")

        val repo = dataSource.repository("a/b")

        assertNull(repo.license)
        assertNull(repo.description)
        assertEquals("b", repo.name)
    }

    @Test fun `draft releases are skipped`() = runTest {
        enqueue(body = """[
            {"id":2,"tag_name":"v2","draft":true,"html_url":"h"},
            {"id":1,"tag_name":"v1","published_at":"2026-11-01T10:00:00Z","html_url":"h"}]""")

        val releases = dataSource.releases("a/b")

        assertEquals(listOf("v1"), releases.map { it.tagName })
        assertEquals(Instant.parse("2026-11-01T10:00:00Z"), releases.single().publishedAt)
    }

    @Test fun `latest release returns the ETag and sends it back next time`() = runTest {
        enqueue(200, """{"id":7,"tag_name":"v7","published_at":"2026-12-01T00:00:00Z","html_url":"h"}""", "ETag" to "\"abc\"")
        enqueue(code = 304)

        val first = dataSource.latestRelease("a/b", etag = null) as LatestReleaseResult.Updated
        assertEquals("v7", first.release?.tagName)
        assertEquals("\"abc\"", first.etag)

        val second = dataSource.latestRelease("a/b", etag = first.etag)
        assertEquals(LatestReleaseResult.NotModified, second)
        server.takeRequest()
        assertEquals("\"abc\"", server.takeRequest().headers["If-None-Match"])
    }

    @Test fun `a repo without releases is not an error`() = runTest {
        enqueue(code = 404, body = """{"message":"Not Found"}""")

        val result = dataSource.latestRelease("a/b", etag = null)

        assertEquals(LatestReleaseResult.Updated(release = null, etag = null), result)
    }

    @Test fun `rate limit becomes a RateLimited error with the reset time`() = runTest {
        enqueue(403, """{"message":"API rate limit exceeded"}""", "x-ratelimit-remaining" to "0", "x-ratelimit-reset" to "1796313600")

        try {
            dataSource.search("kotlin", null, 1, 30)
            fail("expected RateLimited")
        } catch (e: RadarError.RateLimited) {
            assertEquals(Instant.ofEpochSecond(1_796_313_600), e.resetsAt)
        }
    }

    @Test fun `a plain 403 is a server error, not a rate limit`() = runTest {
        enqueue(403, """{"message":"Forbidden"}""", "x-ratelimit-remaining" to "42")

        try {
            dataSource.repository("a/b")
            fail("expected Server")
        } catch (e: RadarError.Server) {
            assertEquals(403, e.code)
        }
    }

    @Test fun `missing repo is NotFound`() = runTest {
        enqueue(404, """{"message":"Not Found"}""")
        try {
            dataSource.repository("a/gone")
            fail("expected NotFound")
        } catch (_: RadarError.NotFound) {
        }
    }

    @Test fun `network failure is Offline`() = runTest {
        server.close()
        try {
            dataSource.repository("a/b")
            fail("expected Offline")
        } catch (_: RadarError.Offline) {
        }
    }

    @Test fun `malformed names are rejected before any request`() = runTest {
        try {
            dataSource.repository("not-a-repo")
            fail("expected IllegalArgumentException")
        } catch (_: IllegalArgumentException) {
        }
        assertEquals(0, server.requestCount)
    }
}
