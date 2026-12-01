package com.duoc.aquachileapp.repository

import com.duoc.aquachileapp.data.Remote.*

class WeatherRepository {

    suspend fun obtenerClima(
        latitude: Double,
        longitude: Double
    ): WeatherResponseDto {
        return WeatherRetrofitClient.api.obtenerClima(
            latitude = latitude,
            longitude = longitude
        )
    }

    suspend fun buscarCiudades(
        nombre: String
    ): List<CiudadClimaDto> {
        return GeocodingClient.api
            .buscar(nombre)
            .results.orEmpty()
    }
}