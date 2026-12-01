package com.duoc.aquachileapp.data.Remote

import com.google.gson.annotations.SerializedName

data class WeatherResponseDto(
    val current: CurrentWeatherDto?,
    val daily: DailyWeatherDto?
)

data class CurrentWeatherDto(
    @SerializedName("temperature_2m")
    val temperatura: Double?,

    @SerializedName("weather_code")
    val weatherCode: Int?,

    @SerializedName("apparent_temperature")
    val sensacion: Double? = null,

    @SerializedName("relative_humidity_2m")
    val humedad: Int? = null,

    @SerializedName("wind_speed_10m")
    val viento: Double? = null,

    @SerializedName("wind_direction_10m")
    val direccionViento: Int? = null,

    @SerializedName("is_day")
    val esDia: Int? = null,

    val time: String? = null
)

data class DailyWeatherDto(
    @SerializedName("temperature_2m_max")
    val maxima: List<Double>?,

    @SerializedName("temperature_2m_min")
    val minima: List<Double>?,

    val time: List<String>? = null,

    @SerializedName("weather_code")
    val codigos: List<Int>? = null,

    @SerializedName("precipitation_probability_max")
    val precipitacion: List<Int>? = null
)