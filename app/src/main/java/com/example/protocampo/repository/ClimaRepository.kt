package com.example.protocampo.repository

import com.example.protocampo.repository.remote.ClimaApi
import com.example.protocampo.repository.remote.RetrofitClient
import kotlinx.coroutines.CancellationException

/** Datos del clima que muestra la app (modelo propio, independiente del JSON). */
data class Clima(
    val temperatura: Double,
    val humedad: Double?,
    val viento: Double?,
    val hora: String?
)

/**
 * Repositorio de la API EXTERNA de clima (Open-Meteo).
 * No toca Room ni el microservicio: solo consulta y devuelve el clima actual.
 * Se usa para registrar la temperatura ambiente de la prueba eléctrica.
 */
class ClimaRepository(
    private val api: ClimaApi = RetrofitClient.climaApi
) {

    suspend fun obtenerClima(latitud: Double, longitud: Double): Result<Clima> =
        try {
            val respuesta = api.climaActual(latitud, longitud, VARIABLES, "auto")
            val actual = respuesta.body()?.current
            val temperatura = actual?.temperatura
            if (respuesta.isSuccessful && temperatura != null) {
                Result.success(Clima(temperatura, actual?.humedad, actual?.viento, actual?.time))
            } else {
                Result.failure(IllegalStateException("La API de clima respondió ${respuesta.code()}"))
            }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }

    companion object {
        /** Variables que se piden a Open-Meteo (parámetro "current"). */
        const val VARIABLES = "temperature_2m,relative_humidity_2m,wind_speed_10m"
    }
}
