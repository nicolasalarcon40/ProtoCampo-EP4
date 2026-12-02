package com.example.protocampo.view.utils

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * Indica si el registro ya está en el microservicio (remoteId != null)
 * o si sigue pendiente de sincronizar (guardado solo en el teléfono).
 */
@Composable
fun EstadoSincronizacion(remoteId: Long?, modifier: Modifier = Modifier) {
    val sincronizado = remoteId != null
    val color = if (sincronizado) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
    Row(modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(
            if (sincronizado) Icons.Default.CloudDone else Icons.Default.CloudUpload,
            contentDescription = null,
            tint = color,
            modifier = Modifier.size(18.dp)
        )
        Text(
            if (sincronizado) "  Sincronizado con el servidor (id remoto $remoteId)"
            else "  Pendiente de sincronizar (solo en el teléfono)",
            color = color,
            style = MaterialTheme.typography.bodySmall
        )
    }
}
