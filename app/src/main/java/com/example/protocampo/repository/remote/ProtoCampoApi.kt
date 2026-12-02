package com.example.protocampo.repository.remote

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

/**
 * ApiService del MICROSERVICIO PROPIO (Spring Boot).
 * Es como un DAO, pero en vez de SQL hace peticiones HTTP.
 * Las rutas deben coincidir EXACTAMENTE con los @RestController del backend.
 * Cada función es suspend: se ejecuta en una corrutina sin congelar la pantalla.
 */
interface ProtoCampoApi {

    @GET("api/estado")
    suspend fun estado(): Response<EstadoServidorDto>

    // ----------------------------- Equipos -----------------------------

    @GET("api/equipos")
    suspend fun listarEquipos(): Response<List<EquipoDto>>

    @POST("api/equipos")
    suspend fun crearEquipo(@Body equipo: EquipoDto): Response<EquipoDto>

    @PUT("api/equipos/{id}")
    suspend fun actualizarEquipo(@Path("id") id: Long, @Body equipo: EquipoDto): Response<EquipoDto>

    @DELETE("api/equipos/{id}")
    suspend fun eliminarEquipo(@Path("id") id: Long): Response<Unit>

    // ---------------------------- Protocolos ----------------------------

    @GET("api/protocolos")
    suspend fun listarProtocolos(): Response<List<ProtocoloDto>>

    @POST("api/protocolos")
    suspend fun crearProtocolo(@Body protocolo: ProtocoloDto): Response<ProtocoloDto>

    @PUT("api/protocolos/{id}")
    suspend fun actualizarProtocolo(@Path("id") id: Long, @Body protocolo: ProtocoloDto): Response<ProtocoloDto>

    @DELETE("api/protocolos/{id}")
    suspend fun eliminarProtocolo(@Path("id") id: Long): Response<Unit>
}
