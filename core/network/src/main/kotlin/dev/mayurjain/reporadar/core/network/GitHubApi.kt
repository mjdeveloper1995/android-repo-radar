package dev.mayurjain.reporadar.core.network

import dev.mayurjain.reporadar.core.network.model.ReleaseDto
import dev.mayurjain.reporadar.core.network.model.RepoDto
import dev.mayurjain.reporadar.core.network.model.SearchResponseDto
import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Header
import retrofit2.http.Path
import retrofit2.http.Query

/** The slice of the GitHub REST API the app uses. https://docs.github.com/rest */
interface GitHubApi {
    @GET("search/repositories")
    suspend fun searchRepositories(
        @Query("q") query: String,
        @Query("sort") sort: String?,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int,
        @Query("order") order: String = "desc",
    ): SearchResponseDto

    @GET("repos/{owner}/{repo}")
    suspend fun repository(@Path("owner") owner: String, @Path("repo") repo: String): RepoDto

    @GET("repos/{owner}/{repo}/releases")
    suspend fun releases(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Query("per_page") perPage: Int,
    ): List<ReleaseDto>

    /** Sending the last ETag turns an unchanged answer into a free `304 Not Modified`. */
    @GET("repos/{owner}/{repo}/releases/latest")
    suspend fun latestRelease(
        @Path("owner") owner: String,
        @Path("repo") repo: String,
        @Header("If-None-Match") etag: String?,
    ): Response<ReleaseDto>
}
