package com.aulafelis.app.ui.auth

import com.aulafelis.app.domain.model.PoliticaContrasena
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.aulafelis.app.recursos.Res
import com.aulafelis.app.recursos.logo_aulafelis
import org.jetbrains.compose.resources.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecuperarContrasenaScreen(
    onBack: () -> Unit,
    viewModel: RecuperarContrasenaViewModel = koinViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 28.dp, vertical = 40.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(bottom = 40.dp)
        ) {
            Image(
                painter = painterResource(Res.drawable.logo_aulafelis),
                contentDescription = "AulaFelis",
                modifier = Modifier.width(200.dp).height(80.dp)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                "Recuperar contraseña",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            elevation = CardDefaults.cardElevation(4.dp)
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                when (uiState.paso) {
                    RecuperarPaso.SOLICITAR_OTP -> PasoSolicitarOtp(
                        uiState = uiState,
                        onSolicitar = { dni, rol -> viewModel.solicitarOtp(dni, rol) },
                        onUsarRespaldo = { dni, rol, codigo -> viewModel.usarCodigoRespaldo(dni, rol, codigo) },
                        onBack = onBack
                    )
                    RecuperarPaso.VERIFICAR_OTP -> PasoVerificarOtp(
                        uiState = uiState,
                        onVerificar = { otp -> viewModel.verificarOtp(otp) }
                    )
                    RecuperarPaso.NUEVA_CONTRASENA -> PasoNuevaContrasena(
                        uiState = uiState,
                        onResetear = { nueva, confirmar -> viewModel.resetearContrasena(nueva, confirmar) }
                    )
                    RecuperarPaso.COMPLETADO -> PasoCompletado(
                        mensaje = uiState.mensajeExito ?: "Contraseña actualizada",
                        onVolverLogin = onBack
                    )
                }

                ErrorCard(uiState.error)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PasoSolicitarOtp(
    uiState: RecuperarUiState,
    onSolicitar: (String, String) -> Unit,
    onUsarRespaldo: (dni: String, rol: String, codigo: String) -> Unit,
    onBack: () -> Unit
) {
    var dni by remember { mutableStateOf("") }
    var conRespaldo by remember { mutableStateOf(false) }
    var codigo by remember { mutableStateOf("") }
    var rolSeleccionado by remember { mutableStateOf(ROLES[0]) }
    var rolExpanded by remember { mutableStateOf(false) }

    Row(verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack) {
            Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Volver")
        }
        Text(
            "Paso 1 de 3",
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold
        )
    }

    Text(
        "Ingresa tu DNI y rol para recibir un código de verificación en tu correo electrónico.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedTextField(
        value = dni,
        onValueChange = { if (it.length <= 8) dni = it.filter { c -> c.isDigit() } },
        label = { Text("DNI") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small
    )

    ExposedDropdownMenuBox(
        expanded = rolExpanded,
        onExpandedChange = { rolExpanded = it },
        modifier = Modifier.fillMaxWidth()
    ) {
        OutlinedTextField(
            value = rolSeleccionado,
            onValueChange = {},
            readOnly = true,
            label = { Text("Rol") },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = rolExpanded) },
            modifier = Modifier
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .fillMaxWidth(),
            shape = MaterialTheme.shapes.small
        )
        ExposedDropdownMenu(
            expanded = rolExpanded,
            onDismissRequest = { rolExpanded = false }
        ) {
            ROLES.forEach { rol ->
                DropdownMenuItem(
                    text = { Text(rol) },
                    onClick = { rolSeleccionado = rol; rolExpanded = false }
                )
            }
        }
    }

    if (conRespaldo) {
        OutlinedTextField(
            value = codigo,
            onValueChange = { if (it.length <= MAX_CODIGO_RESPALDO) codigo = it },
            label = { Text("Código de respaldo") },
            supportingText = { Text("Uno de los códigos que generaste en Sesiones. Cada código sirve una sola vez.") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.small
        )
    }

    Button(
        onClick = { if (conRespaldo) onUsarRespaldo(dni, rolSeleccionado, codigo) else onSolicitar(dni, rolSeleccionado) },
        enabled = !uiState.isLoading && dni.length == 8 && (!conRespaldo || codigo.isNotBlank()),
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = MaterialTheme.shapes.small
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text(if (conRespaldo) "Usar código de respaldo" else "Enviar código", fontWeight = FontWeight.Bold)
        }
    }

    TextButton(onClick = { conRespaldo = !conRespaldo }, modifier = Modifier.fillMaxWidth()) {
        Text(if (conRespaldo) "Mejor recibir un código por correo" else "No tengo acceso a mi correo: usar código de respaldo")
    }
}

@Composable
private fun PasoVerificarOtp(
    uiState: RecuperarUiState,
    onVerificar: (String) -> Unit
) {
    var otp by remember { mutableStateOf("") }

    Text(
        "Paso 2 de 3",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )

    uiState.emailEnmascarado?.let { email ->
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.secondaryContainer
            ),
            shape = MaterialTheme.shapes.small
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Email,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer
                )
                Text(
                    "Código enviado a $email",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            }
        }
    }

    Text(
        "Ingresa el código de 6 dígitos que recibiste.",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedTextField(
        value = otp,
        onValueChange = { if (it.length <= 6) otp = it.filter { c -> c.isDigit() } },
        label = { Text("Código OTP") },
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small
    )

    Button(
        onClick = { onVerificar(otp) },
        enabled = !uiState.isLoading && otp.length == 6,
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = MaterialTheme.shapes.small
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text("Verificar código", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PasoNuevaContrasena(
    uiState: RecuperarUiState,
    onResetear: (String, String) -> Unit
) {
    var nueva by remember { mutableStateOf("") }
    var confirmar by remember { mutableStateOf("") }

    Text(
        "Paso 3 de 3",
        style = MaterialTheme.typography.titleLarge,
        fontWeight = FontWeight.Bold
    )

    Text(
        "Ingresa tu nueva contraseña. ${PoliticaContrasena.AYUDA}",
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )

    OutlinedTextField(
        value = nueva,
        onValueChange = { nueva = PoliticaContrasena.normalizar(it) },
        label = { Text("Nueva contraseña") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small
    )

    OutlinedTextField(
        value = confirmar,
        onValueChange = { confirmar = PoliticaContrasena.normalizar(it) },
        label = { Text("Confirmar contraseña") },
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
        singleLine = true,
        modifier = Modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.small
    )

    Button(
        onClick = { onResetear(nueva, confirmar) },
        enabled = !uiState.isLoading && nueva.length >= 4 && confirmar.isNotEmpty(),
        modifier = Modifier.fillMaxWidth().height(50.dp),
        shape = MaterialTheme.shapes.small
    ) {
        if (uiState.isLoading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp
            )
        } else {
            Text("Cambiar contraseña", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun PasoCompletado(
    mensaje: String,
    onVolverLogin: () -> Unit
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Icon(
            Icons.Default.CheckCircle,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(64.dp)
        )

        Text(
            mensaje,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center
        )

        Text(
            "Ya puedes iniciar sesión con tu nueva contraseña.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )

        Button(
            onClick = onVolverLogin,
            modifier = Modifier.fillMaxWidth().height(50.dp),
            shape = MaterialTheme.shapes.small
        ) {
            Text("Volver al inicio de sesión", fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun ErrorCard(error: String?) {
    AnimatedVisibility(
        visible = error != null,
        enter = fadeIn() + expandVertically(),
        exit = fadeOut() + shrinkVertically()
    ) {
        error?.let {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                shape = MaterialTheme.shapes.small
            ) {
                Text(
                    text = it,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.padding(12.dp),
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}
