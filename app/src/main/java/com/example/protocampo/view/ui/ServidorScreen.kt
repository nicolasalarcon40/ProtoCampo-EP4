package com.example.protocampo.view.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudOff
import androidx.compose.material.icons.filled.Sync
import androidx.compose.material.icons.filled.Dns
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.protocampo.repository.remote.EquipoDto
import com.example.protocampo.viewmodels.ServidorViewModel

/**
 * Pantalla "Servidor": muestra lo que hay en el MICROSERVICIO Spring Boot (GET)
 * y permite enviar los registros pendientes (guardados sin conexión).
 */
@Composable
fun ServidorScreen(viewModel: ServidorViewModel = viewModel()) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val pendientes by viewModel.pendientes.collectAsStateWithLifecycle()

    // Al abrir la pantalla se consultan los datos del servidor
    LaunchedEffect(Unit) { viewModel.cargarDatosServidor() }

    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        ElevatedCard(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        if (estado.conectado == false) Icons.Default.CloudOff else Icons.Default.Dns,
                        contentDescription = null
                    )
                    Text("  Microservicio Spring Boot", style = MaterialTheme.typography.titleMedium)
                }
                Text("URL: ${viewModel.urlServidor}", style = MaterialTheme.typography.bodySmall)
                Text(
                    when (estado.conectado) {
                        true -> "Estado: conectado ✓"
                        false -> "Estado: sin conexión"
                        null -> "Estado: consultando..."
                    },
                    style = MaterialTheme.typography.bodyMedium
                )
                Text("Pendientes de enviar: $pendientes", style = MaterialTheme.typography.bodyMedium)
                estado.mensaje?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = viewModel::sincronizarPendientes, enabled = !estado.cargando) {
                Icon(Icons.Default.Sync, contentDescription = null)
                Text("  Sincronizar")
            }
            OutlinedButton(onClick = viewModel::cargarDatosServidor, enabled = !estado.cargando) {
                Icon(Icons.Default.Refresh, contentDescription = null)
                Text("  Actualizar")
            }
            if (estado.cargando) CircularProgressIndicator(Modifier.size(32.dp))
        }

        Text(
            "En el servidor: ${estado.equipos.size} equipos · ${estado.protocolos.size} protocolos",
            style = MaterialTheme.typography.titleSmall
        )

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(estado.equipos, key = { it.id ?: it.codigo.hashCode().toLong() }) { equipo ->
                FilaEquipoServidor(
                    equipo = equipo,
                    cantidadProtocolos = estado.protocolos.count { it.equipoId == equipo.id }
                )
            }
        }
    }
}

@Composable
private fun FilaEquipoServidor(equipo: EquipoDto, cantidadProtocolos: Int) {
    Card(Modifier.fillMaxWidth()) {
        Column(Modifier.padding(12.dp)) {
            Text("${equipo.codigo} · ${equipo.tipo}", style = MaterialTheme.typography.titleSmall)
            Text(equipo.cliente, style = MaterialTheme.typography.bodySmall)
            Text(
                "id en servidor: ${equipo.id} · protocolos: $cantidadProtocolos",
                style = MaterialTheme.typography.bodySmall
            )
        }
    }
}
