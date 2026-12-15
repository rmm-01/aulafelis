package com.aulafelis.app.ui.common

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier

/**
 * Deslizar hacia abajo para recargar, para envolver el cuerpo de un `Scaffold` que ya aplica su
 * propio `padding`. Ocupa toda el área y solo baja el indicador bajo la topbar: así el contenido no
 * recibe el padding dos veces ni el indicador queda tapado por la barra.
 *
 * Solo dispara si el contenido es desplazable (LazyColumn, verticalScroll): el gesto llega por nested scroll.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RecargaDeslizando(
    refrescando: Boolean,
    onRefrescar: () -> Unit,
    padding: PaddingValues,
    content: @Composable BoxScope.() -> Unit
) {
    val estado = rememberPullToRefreshState()
    PullToRefreshBox(
        isRefreshing = refrescando,
        onRefresh = onRefrescar,
        state = estado,
        modifier = Modifier.fillMaxSize(),
        indicator = {
            PullToRefreshDefaults.Indicator(
                state = estado,
                isRefreshing = refrescando,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = padding.calculateTopPadding())
            )
        },
        content = content
    )
}
