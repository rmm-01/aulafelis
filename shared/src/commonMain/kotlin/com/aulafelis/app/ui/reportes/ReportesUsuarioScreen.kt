package com.aulafelis.app.ui.reportes

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ReportesUsuarioScreen(
    onBack: () -> Unit,
    viewModel: ReportesUsuarioViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    var tipo by remember { mutableStateOf("Bug") }
    var descripcion by remember { mutableStateOf("") }
    var propuesta by remember { mutableStateOf("") }
    var tipoExpanded by remember { mutableStateOf(false) }

    val tipos = listOf("Bug", "Mejora", "Pregunta", "Otro")

    if (uiState.enviado) {
        AlertDialog(
            onDismissRequest = { viewModel.resetear(); onBack() },
            title = { Text("¡Reporte enviado!") },
            text = { Text("Gracias por tu feedback. Tu reporte será revisado por el equipo.") },
            confirmButton = {
                TextButton(onClick = { viewModel.resetear(); onBack() }) { Text("Aceptar") }
            },
            icon = { Icon(Icons.Default.CheckCircle, null, tint = MaterialTheme.colorScheme.primary) }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Reportar problema") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Volver")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                ),
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                "¿Encontraste un problema o tienes una sugerencia?",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            ExposedDropdownMenuBox(
                expanded = tipoExpanded,
                onExpandedChange = { tipoExpanded = it }
            ) {
                OutlinedTextField(
                    value = tipo,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Tipo") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(tipoExpanded) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                )
                ExposedDropdownMenu(
                    expanded = tipoExpanded,
                    onDismissRequest = { tipoExpanded = false }
                ) {
                    tipos.forEach { t ->
                        DropdownMenuItem(
                            text = { Text(t) },
                            onClick = { tipo = t; tipoExpanded = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = descripcion,
                onValueChange = { descripcion = it },
                label = { Text("Descripción *") },
                supportingText = { Text("${descripcion.length}/2000 (mínimo 20)") },
                minLines = 4,
                maxLines = 8,
                modifier = Modifier.fillMaxWidth(),
                isError = descripcion.isNotEmpty() && descripcion.length < 20
            )

            OutlinedTextField(
                value = propuesta,
                onValueChange = { propuesta = it },
                label = { Text("Propuesta de solución (opcional)") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier.fillMaxWidth()
            )

            if (uiState.errorEnvio != null) {
                Text(
                    uiState.errorEnvio!!,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodySmall
                )
            }

            Spacer(Modifier.weight(1f))

            Button(
                onClick = { viewModel.enviarReporte(tipo, descripcion, propuesta) },
                enabled = !uiState.enviando && descripcion.length >= 20,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.enviando) {
                    CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = MaterialTheme.colorScheme.onPrimary)
                    Spacer(Modifier.width(8.dp))
                }
                Text("Enviar reporte")
            }
        }
    }
}
