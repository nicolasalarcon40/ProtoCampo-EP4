package com.example.protocampo.repository.remote

import com.example.protocampo.repository.models.Equipo
import com.example.protocampo.repository.models.Protocolo

/*
 * Mapeadores: convierten las entidades de Room (base local) en DTO (JSON para el servidor).
 * Así la tabla local y el JSON pueden ser distintos sin afectarse entre sí.
 */

fun Equipo.toDto(): EquipoDto = EquipoDto(
    id = remoteId,
    codigo = codigo,
    tipo = tipo,
    marca = marca,
    cliente = cliente,
    instalacion = instalacion
)

/** El protocolo necesita el id que tiene SU EQUIPO en el servidor (no el id local). */
fun Protocolo.toDto(equipoRemoteId: Long): ProtocoloDto = ProtocoloDto(
    id = remoteId,
    equipoId = equipoRemoteId,
    tipoPrueba = tipoPrueba,
    valorMedido = valorMedido,
    unidad = unidad,
    tensionPruebaKv = tensionPruebaKv,
    temperaturaC = temperaturaC,
    resultado = resultado,
    observaciones = observaciones,
    fechaHora = fechaHora,
    latitud = latitud,
    longitud = longitud,
    tecnicoNombre = tecnicoNombre
)
