package com.example.protocampo.repository.remote

import com.google.gson.annotations.SerializedName

/*
 * DTO = Data Transfer Object: data class que representa el JSON que viaja por la red.
 * No son tablas de Room: solo sirven para enviar y recibir datos con Retrofit.
 * Gson llena cada campo buscando una clave del JSON con el MISMO nombre.
 */

/** JSON de un equipo en el microservicio (Spring Boot). */
data class EquipoDto(
    val id: Long? = null,       // id del servidor (null al crear)
    val codigo: String,
    val tipo: String,
    val marca: String,
    val cliente: String,
    val instalacion: String
)

/** JSON de un protocolo en el microservicio. equipoId es el id del equipo EN EL SERVIDOR. */
data class ProtocoloDto(
    val id: Long? = null,
    val equipoId: Long,
    val equipoCodigo: String? = null, // solo viene en las respuestas
    val tipoPrueba: String,
    val valorMedido: Double,
    val unidad: String,
    val tensionPruebaKv: Double,
    val temperaturaC: Double,
    val resultado: String,
    val observaciones: String,
    val fechaHora: Long,
    val latitud: Double? = null,
    val longitud: Double? = null,
    val tecnicoNombre: String
)

/** Respuesta de GET /api/estado del microservicio. */
data class EstadoServidorDto(
    val servicio: String? = null,
    val estado: String? = null,
    val equipos: Long? = null,
    val protocolos: Long? = null
)

// ------------------------ API externa: Open-Meteo ------------------------

/** Respuesta de https://api.open-meteo.com/v1/forecast (solo usamos "current"). */
data class ClimaRespuesta(
    val current: ClimaActualDto? = null
)

/** @SerializedName conecta el nombre del JSON con el nombre de la variable en Kotlin. */
data class ClimaActualDto(
    val time: String? = null,
    @SerializedName("temperature_2m") val temperatura: Double? = null,
    @SerializedName("relative_humidity_2m") val humedad: Double? = null,
    @SerializedName("wind_speed_10m") val viento: Double? = null
)
