package com.masjidconnect.app.data.remote

import com.google.gson.Gson
import com.google.gson.GsonBuilder
import com.masjidconnect.app.BuildConfig
import com.masjidconnect.app.data.local.SessionManager
import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object ApiClient {

    @Volatile
    private var cachedBaseUrl: String? = null

    @Volatile
    private var cachedService: MasjidApiService? = null

    val gson: Gson by lazy {
        GsonBuilder()
            .registerTypeAdapter(Double::class.java, FlexibleDoubleAdapter())
            .registerTypeAdapter(java.lang.Double.TYPE, FlexibleDoubleAdapter())
            .registerTypeAdapter(java.lang.Double::class.java, FlexibleNullableDoubleAdapter())
            .registerTypeAdapter(Boolean::class.java, FlexibleBooleanAdapter())
            .registerTypeAdapter(java.lang.Boolean.TYPE, FlexibleBooleanAdapter())
            .create()
    }

    fun getService(sessionManager: SessionManager): MasjidApiService {
        val targetBaseUrl = sessionManager.getBaseUrl()
        val existing = cachedService
        if (existing != null && cachedBaseUrl == targetBaseUrl) {
            return existing
        }

        synchronized(this) {
            val recheck = cachedService
            if (recheck != null && cachedBaseUrl == targetBaseUrl) {
                return recheck
            }

            val authInterceptor = Interceptor { chain ->
                val builder = chain.request().newBuilder()
                    .header("Accept", "application/json")
                val token = sessionManager.getToken()
                if (!token.isNullOrBlank()) {
                    builder.header("Authorization", "Bearer $token")
                }
                chain.proceed(builder.build())
            }

            val loggingInterceptor = HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) {
                    HttpLoggingInterceptor.Level.BODY
                } else {
                    HttpLoggingInterceptor.Level.NONE
                }
            }

            val client = OkHttpClient.Builder()
                .addInterceptor(authInterceptor)
                .addInterceptor(loggingInterceptor)
                .connectTimeout(20, TimeUnit.SECONDS)
                .readTimeout(30, TimeUnit.SECONDS)
                .writeTimeout(60, TimeUnit.SECONDS)
                .build()

            val retrofit = Retrofit.Builder()
                .baseUrl(targetBaseUrl)
                .client(client)
                .addConverterFactory(GsonConverterFactory.create(gson))
                .build()

            val service = retrofit.create(MasjidApiService::class.java)
            cachedBaseUrl = targetBaseUrl
            cachedService = service
            return service
        }
    }

    fun invalidate() {
        cachedService = null
        cachedBaseUrl = null
    }
}
