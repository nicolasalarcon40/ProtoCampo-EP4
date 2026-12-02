package com.example.protocampo.repository.remote

import retrofit2.Response
import retrofit2.http.GET
import retrofit2.http.Query

/**
 * ApiService de la API EXTERNA Open-Meteo (gratuita, sin API key).
 * Ejemplo de URL final:
 * https://api.open-meteo.com/v1/forecast?latitude=-33.45&longitude=-70.66&current=temperature_2m,...
 * Cada @Query agrega un parámetro "?nombre=valor" a la URL.
 */
interface ClimaApi {

    @GET("v1/forecast")
    suspend fun climaActual(
        @Query("latitude") latitud: Double,
        @Query("longitude") longitud: Double,
        @Query("current") variables: String,
        @Query("timezone") zonaHoraria: String
    ): Response<ClimaRespuesta>
}
