package com.duoc.aquachileapp.data.Remote

import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query

data class CiudadClimaDto(
    val id: Long,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val country: String? = null,
    val admin1: String? = null
)

data class GeocodingResponse(
    val results: List<CiudadClimaDto>? = null
)

interface GeocodingApi {

    @GET("v1/search")
    suspend fun buscar(
        @Query("name")
        nombre: String,

        @Query("count")
        cantidad: Int = 15,

        @Query("language")
        idioma: String = "es",

        @Query("countryCode")
        pais: String = "CL",

        @Query("format")
        formato: String = "json"
    ): GeocodingResponse
}

object GeocodingClient {

    val api: GeocodingApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://geocoding-api.open-meteo.com/")
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(GeocodingApi::class.java)
    }
}