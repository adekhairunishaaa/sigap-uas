package com.sigap.app.data.remote

import com.sigap.app.data.model.QuakeResponse
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import java.util.concurrent.TimeUnit

/** Endpoint terbuka BMKG: https://data.bmkg.go.id/ */
interface BmkgApi {
    @GET("gempadirasakan.json")
    suspend fun felt(): QuakeResponse

    @GET("gempaterkini.json")
    suspend fun recent(): QuakeResponse
}

object Network {
    val bmkg: BmkgApi by lazy {
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
        Retrofit.Builder()
            .baseUrl("https://data.bmkg.go.id/DataMKG/TEWS/")
            .client(client)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BmkgApi::class.java)
    }
}
