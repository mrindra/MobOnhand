package com.onhandrecipes.mobile.data.remote

import okhttp3.OkHttpClient
import java.util.concurrent.TimeUnit

/** Where the site lives and how we identify ourselves. */
object OnHandConfig {
    const val BASE_URL = "https://onhandrecipes.blog"
    const val USER_AGENT =
        "Mozilla/5.0 (Linux; Android 14) OnHandRecipes/1.0 (native app; +https://onhandrecipes.blog)"

    fun absolute(path: String): String = when {
        path.isBlank() -> ""
        path.startsWith("http") -> path
        else -> BASE_URL + path
    }
}

/** One shared OkHttp client for the whole app. */
object OnHandHttp {
    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .writeTimeout(25, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .addInterceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", OnHandConfig.USER_AGENT)
                    .header("Accept-Language", "en")
                    .build()
                chain.proceed(request)
            }
            .build()
    }
}
