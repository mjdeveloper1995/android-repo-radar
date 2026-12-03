package dev.mayurjain.reporadar.core.network.di

import android.content.Context
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.mayurjain.reporadar.core.network.BuildConfig
import dev.mayurjain.reporadar.core.network.GitHubApi
import dev.mayurjain.reporadar.core.network.GitHubDataSource
import dev.mayurjain.reporadar.core.network.RetrofitGitHubDataSource
import kotlinx.serialization.json.Json
import okhttp3.Cache
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class NetworkModule {

    @Binds
    internal abstract fun bindDataSource(impl: RetrofitGitHubDataSource): GitHubDataSource

    companion object {
        private const val BASE_URL = "https://api.github.com/"

        @Provides
        @Singleton
        fun json(): Json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
        }

        /** Shared by Retrofit and Coil, so API calls and avatars use one connection pool. */
        @Provides
        @Singleton
        fun okHttp(@ApplicationContext context: Context): OkHttpClient = OkHttpClient.Builder()
            .cache(Cache(File(context.cacheDir, "http"), 20L * 1024 * 1024))
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(gitHubHeaders(BuildConfig.GITHUB_TOKEN))
            .apply {
                if (BuildConfig.DEBUG) {
                    addInterceptor(HttpLoggingInterceptor().setLevel(HttpLoggingInterceptor.Level.BASIC))
                }
            }
            .build()

        @Provides
        @Singleton
        fun api(client: OkHttpClient, json: Json): GitHubApi = createGitHubApi(BASE_URL.toHttpUrl(), client, json)
    }
}

internal fun createGitHubApi(baseUrl: HttpUrl, client: OkHttpClient, json: Json): GitHubApi = Retrofit.Builder()
    .baseUrl(baseUrl)
    .client(client)
    .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
    .build()
    .create(GitHubApi::class.java)

/** Only api.github.com gets the token, never the avatar CDN. */
internal fun gitHubHeaders(token: String, apiHost: String = "api.github.com") = Interceptor { chain ->
    val request = chain.request()
    if (request.url.host != apiHost) return@Interceptor chain.proceed(request)
    chain.proceed(
        request.newBuilder()
            .header("Accept", "application/vnd.github+json")
            .header("X-GitHub-Api-Version", "2022-11-28")
            .header("User-Agent", "RepoRadar-Android")
            .apply { if (token.isNotBlank()) header("Authorization", "Bearer $token") }
            .build(),
    )
}
