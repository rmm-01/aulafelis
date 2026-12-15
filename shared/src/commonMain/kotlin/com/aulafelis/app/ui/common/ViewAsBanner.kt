package com.aulafelis.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.SupervisorAccount
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.aulafelis.app.domain.model.ViewAsIdentity
import com.aulafelis.app.core.session.ViewAsSessionHolder
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

class ViewAsBannerViewModel(
    private val viewAsSessionHolder: ViewAsSessionHolder
) : ViewModel() {
    val activa: StateFlow<ViewAsIdentity?> = viewAsSessionHolder.activa

    fun salir(onSalido: () -> Unit) {
        viewModelScope.launch {
            viewAsSessionHolder.salir()
            onSalido()
        }
    }
}

/**
 * Envuelve una pantalla soportada por "ver como" con un banner fijo arriba mientras
 * haya una identidad impersonada activa. Se aplica a nivel de NavGraph, no dentro de cada Screen.
 */
@Composable
fun ViewAsAware(
    onSalir: () -> Unit,
    viewModel: ViewAsBannerViewModel = koinViewModel(),
    content: @Composable () -> Unit
) {
    val activa by viewModel.activa.collectAsState()
    Column(Modifier.fillMaxSize()) {
        activa?.let { identidad ->
            ViewAsBanner(identidad = identidad, onSalir = { viewModel.salir(onSalir) })
        }
        Box(Modifier.weight(1f)) { content() }
    }
}

@Composable
private fun ViewAsBanner(identidad: ViewAsIdentity, onSalir: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.tertiaryContainer)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Icon(
            Icons.Default.SupervisorAccount,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onTertiaryContainer
        )
        Text(
            "Viendo como: ${identidad.nombreCompleto} (${identidad.rol})",
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.Medium,
            color = MaterialTheme.colorScheme.onTertiaryContainer,
            modifier = Modifier.weight(1f)
        )
        TextButton(onClick = onSalir) { Text("Salir") }
    }
}
