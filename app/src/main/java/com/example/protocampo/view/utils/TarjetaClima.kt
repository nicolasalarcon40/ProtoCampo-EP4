package com.example.protocampo.view.utils

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Cloud
import androidx.compose.material.icons.filled.Thermostat
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.protocampo.viewmodels.ClimaViewModel
import java.util.Locale

/**
 * API EXTERNA (Open-Meteo): muestra el clima actual en la ubicación del protocolo.
 * La temperatura ambiente es un dato clave en pruebas de aislamiento eléctrico.
 * Solo rellena el campo "Temperatura" si el técnico lo pide: no toca Room ni el microservicio.
 */
@Composable
fun TarjetaClima(
    latitud: Double?,
    longitud: Double?,
    onUsarTemperatura: (String) -> Unit,
    climaViewModel: ClimaViewModel = viewModel()
) {
    val estado by climaViewModel.estado.collectAsStateWithLifecycle()
    val clima = estado.clima

    Card(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.Thermostat, contentDescription = null)
                Text("  Clima en la instalación (API externa)", style = MaterialTheme.typography.titleSmall)
            }
            Text(
                if (latitud != null && longitud != null) "Según la ubicación GPS del protocolo"
                else "Sin GPS: se usa Santiago como referencia",
                style = MaterialTheme.typography.bodySmall
            )

            when {
                estado.cargando -> CircularProgressIndicator(Modifier.size(24.dp))
                clima != null -> {
                    Text(
                        String.format(Locale.US, "Temperatura: %.1f °C", clima.temperatura),
                        style = MaterialTheme.typography.titleMedium
                    )
                    clima.humedad?.let { Text(String.format(Locale.US, "Humedad: %.0f %%", it)) }
                    clima.viento?.let { Text(String.format(Locale.US, "Viento: %.1f km/h", it)) }
                    TextButton(onClick = {
                        onUsarTemperatura(String.format(Locale.US, "%.1f", clima.temperatura))
                    }) {
                        Text("Usar esta temperatura en el protocolo")
                    }
                }
                estado.error != null -> Text(
                    estado.error ?: "",
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            OutlinedButton(
                onClick = { climaViewModel.consultar(latitud, longitud) },
                enabled = !estado.cargando
            ) {
                Icon(Icons.Default.Cloud, contentDescription = null)
                Text("  Consultar clima")
            }
        }
    }
}
