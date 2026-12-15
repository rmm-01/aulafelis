package com.aulafelis.app.ui.common

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.aulafelis.app.ui.theme.AulaFelisOnStatus
import com.aulafelis.app.ui.theme.AulaFelisStatusAmber
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen

private val ReconnectingColor = AulaFelisStatusAmber
private val ReconnectedColor = AulaFelisStatusGreen

@Composable
fun ConnectionStatusBanner(reconectando: Boolean, recienReconectado: Boolean) {
    AnimatedVisibility(
        visible = reconectando || recienReconectado,
        enter = expandVertically(),
        exit = shrinkVertically()
    ) {
        val isGreen = recienReconectado && !reconectando
        val bgColor = if (isGreen) ReconnectedColor else ReconnectingColor

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(bgColor)
                .padding(horizontal = 16.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isGreen) {
                Icon(Icons.Default.CheckCircle, null, tint = AulaFelisOnStatus, modifier = Modifier.size(16.dp))
            } else {
                CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = AulaFelisOnStatus)
            }
            Spacer(Modifier.width(8.dp))
            Text(
                if (isGreen) "Conexión restaurada" else "Reconectando...",
                color = AulaFelisOnStatus,
                fontSize = 13.sp
            )
        }
    }
}
