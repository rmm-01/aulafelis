package com.aulafelis.app.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.HelpOutline
import androidx.compose.material.icons.filled.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.aulafelis.app.core.informativo.ModoInformativoController
import org.koin.compose.koinInject

/**
 * Marca un elemento como explicable por el modo informativo (plan xrepo-96). Con el modo
 * apagado es un no-op total — ni intercepta toques ni cambia el aspecto. Con el modo prendido:
 *
 * - Se registra en [ModoInformativoController] mientras está en composición (equivalente a
 *   "montado" en el DOM del web) y se desregistra al salir — así el controlador sabe qué
 *   anclas están visibles sin tener que escanear nada, a diferencia del `MutationObserver`
 *   que usa aulafelis-web.
 * - Gana un resalte visual (borde + tinte) para que se note qué es explicable.
 * - Intercepta el toque en la fase `Initial` (antes que cualquier `clickable` interno lo vea) y
 *   muestra la explicación en vez de ejecutar la acción normal del elemento.
 *
 * A diferencia del listener global de aulafelis-web (con lista de selectores exentos y
 * hold-to-bypass), acá la intercepción es local a cada elemento envuelto: todo lo que **no**
 * lleva este modifier sigue funcionando normal aunque el modo esté activo, así que no hace
 * falta ninguna de esas dos piezas.
 */
fun Modifier.anclaInformativa(codigo: String): Modifier = composed {
    val controller: ModoInformativoController = koinInject()
    val activo by controller.activo.collectAsState()

    DisposableEffect(codigo) {
        controller.registrarAncla(codigo)
        onDispose { controller.desregistrarAncla(codigo) }
    }

    if (!activo) {
        this
    } else {
        val colorResalte = MaterialTheme.colorScheme.tertiary
        val colorFondo = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.25f)
        this
            .background(colorFondo, MaterialTheme.shapes.small)
            .border(1.dp, colorResalte, MaterialTheme.shapes.small)
            .pointerInput(codigo) {
                awaitEachGesture {
                    val evento = awaitPointerEvent(PointerEventPass.Initial)
                    if (evento.changes.any { it.pressed }) {
                        evento.changes.forEach { it.consume() }
                        controller.mostrarExplicacion(codigo)
                    }
                }
            }
    }
}

/**
 * Botón de encendido/apagado del modo informativo, para poner en la topbar de una pantalla.
 * El resaltado del propio ícono usa `tertiary` cuando está activo — mismo lenguaje visual que
 * [anclaInformativa].
 */
@Composable
fun BotonModoInformativo(modifier: Modifier = Modifier, controller: ModoInformativoController = koinInject()) {
    val activo by controller.activo.collectAsState()
    IconButton(onClick = { controller.toggle() }, modifier = modifier) {
        Icon(
            Icons.AutoMirrored.Filled.HelpOutline,
            contentDescription = if (activo) "Salir del modo informativo" else "Activar modo informativo",
            tint = if (activo) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

/**
 * Hoja inferior con la explicación del elemento tocado. Se monta una sola vez a nivel de app
 * (`ui/App.kt`), igual que el callout global de aulafelis-web — así funciona sin importar en qué
 * pantalla del `NavHost` esté el usuario.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExplicacionCalloutHost(controller: ModoInformativoController = koinInject()) {
    val texto by controller.callout.collectAsState()
    val textoActual = texto ?: return

    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(onDismissRequest = { controller.cerrarCallout() }, sheetState = sheetState) {
        Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Row {
                Icon(Icons.Default.Info, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                Spacer(Modifier.width(8.dp))
                Text("Explicación", style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(12.dp))
            Text(textoActual, style = MaterialTheme.typography.bodyMedium)
        }
    }
}
