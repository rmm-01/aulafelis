package com.aulafelis.app.ui.auth

import com.aulafelis.app.domain.model.PoliticaContrasena
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel
import com.aulafelis.app.ui.common.anclaInformativa

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CambiarContrasenaScreen(
    onBack: () -> Unit,
    viewModel: CambiarContrasenaViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    var contrasenaActual by remember { mutableStateOf("") }
    var nuevaContrasena by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }
    var mostrarActual by remember { mutableStateOf(false) }
    var mostrarNueva by remember { mutableStateOf(false) }

    LaunchedEffect(uiState.exito) {
        if (uiState.exito) {
            kotlinx.coroutines.delay(2_000)
            onBack()
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Cambiar Contraseña") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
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
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (uiState.exito) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer
                    ),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            "Contraseña actualizada correctamente",
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
                return@Column
            }

            Text(
                "Ingresa tu contraseña actual y elige una nueva.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            OutlinedTextField(
                value = contrasenaActual,
                onValueChange = { contrasenaActual = it; viewModel.clearError() },
                label = { Text("Contraseña actual") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (mostrarActual) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { mostrarActual = !mostrarActual }) {
                        Icon(
                            if (mostrarActual) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (mostrarActual) "Ocultar" else "Mostrar"
                        )
                    }
                },
                enabled = !uiState.guardando
            )

            OutlinedTextField(
                value = nuevaContrasena,
                onValueChange = { nuevaContrasena = PoliticaContrasena.normalizar(it); viewModel.clearError() },
                label = { Text("Nueva contraseña") },
                supportingText = { Text(PoliticaContrasena.AYUDA) },
                modifier = Modifier.fillMaxWidth().anclaInformativa("cambiar_contrasena.nueva"),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = if (mostrarNueva) VisualTransformation.None else PasswordVisualTransformation(),
                trailingIcon = {
                    IconButton(onClick = { mostrarNueva = !mostrarNueva }) {
                        Icon(
                            if (mostrarNueva) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                            contentDescription = if (mostrarNueva) "Ocultar" else "Mostrar"
                        )
                    }
                },
                enabled = !uiState.guardando
            )

            OutlinedTextField(
                value = confirmar,
                onValueChange = { confirmar = PoliticaContrasena.normalizar(it); viewModel.clearError() },
                label = { Text("Confirmar nueva contraseña") },
                modifier = Modifier.fillMaxWidth(),
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                visualTransformation = PasswordVisualTransformation(),
                isError = confirmar.isNotEmpty() && confirmar != nuevaContrasena,
                enabled = !uiState.guardando
            )

            if (uiState.error != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer
                    ),
                    shape = MaterialTheme.shapes.small
                ) {
                    Text(
                        uiState.error!!,
                        modifier = Modifier.padding(12.dp),
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }

            Button(
                onClick = {
                    viewModel.cambiarContrasena(contrasenaActual, nuevaContrasena, confirmar)
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !uiState.guardando && contrasenaActual.isNotBlank()
                        && nuevaContrasena.isNotBlank() && confirmar.isNotBlank()
            ) {
                if (uiState.guardando) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text("Cambiar contraseña")
            }
        }
    }
}
