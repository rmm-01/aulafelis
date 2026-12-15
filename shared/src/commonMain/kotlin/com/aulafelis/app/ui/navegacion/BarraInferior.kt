package com.aulafelis.app.ui.navegacion

import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Badge
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.style.TextOverflow
import androidx.navigation.NavHostController
import com.aulafelis.app.core.navigation.NavRoutes
import com.aulafelis.app.ui.home.vector

@Composable
fun BarraInferior(
    pestanas: List<PestanaInferior>,
    activa: PestanaInferior,
    /** Número a mostrar sobre cada pestaña, por [PestanaInferior.patron]. */
    insignias: Map<String, Int> = emptyMap(),
    onSeleccionar: (PestanaInferior) -> Unit
) {
    NavigationBar {
        pestanas.forEach { p ->
            NavigationBarItem(
                selected = p == activa,
                onClick = { onSeleccionar(p) },
                icon = {
                    val n = insignias[p.patron] ?: 0
                    BadgedBox(badge = { if (n > 0) Badge { Text(if (n > 99) "99+" else "$n") } }) {
                        Icon(
                            when (p) {
                                PESTANA_INICIO -> Icons.Default.Home
                                PESTANA_MAS -> Icons.Default.Apps
                                else -> p.icono?.vector ?: Icons.Default.Apps
                            },
                            contentDescription = if (n > 0) "$n sin leer" else null
                        )
                    }
                },
                label = { Text(p.titulo, maxLines = 1, overflow = TextOverflow.Ellipsis) }
            )
        }
    }
}

/**
 * Cambio de pestaña con la pila de cada una guardada: al volver a una pestaña se restaura donde se
 * dejó. Tocar la pestaña activa vuelve a su raíz (el gesto habitual en Android e iOS).
 *
 * Se recorta hasta [NavRoutes.HOME] y no hasta el `startDestination` del grafo, porque este puede
 * ser Login u Onboarding, que ya no están en la pila después de entrar.
 */
fun NavHostController.irAPestana(pestana: PestanaInferior, activa: PestanaInferior) {
    if (pestana == activa) {
        if (!popBackStack(pestana.patron, inclusive = false)) navigate(pestana.destino) { launchSingleTop = true }
        return
    }
    navigate(pestana.destino) {
        popUpTo(NavRoutes.HOME) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}
