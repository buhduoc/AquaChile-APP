package com.duoc.aquachileapp.data.Remote

import retrofit2.http.*

interface WeatherApiService {

    @GET("v1/forecast")
    suspend fun obtenerClima(
        @Query("latitude")
        latitude: Double,

        @Query("longitude")
        longitude: Double,

        @Query("current")
        current: String =
            "temperature_2m,weather_code,apparent_temperature,relative_humidity_2m,wind_speed_10m,wind_direction_10m,is_day",

        @Query("daily")
        daily: String =
            "temperature_2m_max,temperature_2m_min,weather_code,precipitation_probability_max",

        @Query("forecast_days")
        forecastDays: Int = 7,

        @Query("timezone")
        timezone: String = "auto"

    ): WeatherResponseDto
}