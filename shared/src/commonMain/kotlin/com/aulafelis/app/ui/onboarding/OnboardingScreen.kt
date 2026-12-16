package com.aulafelis.app.ui.onboarding

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.aulafelis.app.recursos.Res
import com.aulafelis.app.recursos.logo_aulafelis
import com.aulafelis.app.ui.theme.AulaFelisStatusBlue
import com.aulafelis.app.ui.theme.AulaFelisStatusGreen
import com.aulafelis.app.ui.theme.AulaFelisStatusOrange
import com.aulafelis.app.ui.theme.AulaFelisStatusPurple
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.painterResource

data class OnboardingPage(
    val icon: ImageVector,
    val iconTint: Color,
    val titulo: String,
    val descripcion: String,
    val detalles: List<Pair<ImageVector, String>> = emptyList(),
    val usarLogo: Boolean = false
)

@Composable
fun OnboardingScreen(onFinish: () -> Unit) {
    val pages = remember {
        listOf(
            OnboardingPage(
                icon = Icons.Default.School,
                iconTint = AulaFelisStatusGreen,
                titulo = "Bienvenido a AulaFelis",
                descripcion = "Tu plataforma educativa integral para gestionar la vida académica desde cualquier lugar.",
                detalles = listOf(
                    Icons.Default.PhoneAndroid to "Accede desde tu celular",
                    Icons.Default.Sync to "Sincronizado en tiempo real",
                    Icons.Default.Lock to "Seguro y confiable"
                ),
                usarLogo = true
            ),
            OnboardingPage(
                icon = Icons.Default.Dashboard,
                iconTint = AulaFelisStatusBlue,
                titulo = "Todo en un solo lugar",
                descripcion = "Consulta asistencias, calificaciones, horarios y más según tu rol en la institución.",
                detalles = listOf(
                    Icons.Default.CheckCircle to "Control de asistencia diaria",
                    Icons.Default.Grade to "Calificaciones y boletines",
                    Icons.Default.Schedule to "Horarios de clase",
                    Icons.Default.Book to "Contenido de cursos"
                )
            ),
            OnboardingPage(
                icon = Icons.Default.Forum,
                iconTint = AulaFelisStatusPurple,
                titulo = "Comunicación directa",
                descripcion = "Mensajería instantánea, foros por curso y notificaciones para mantenerte conectado.",
                detalles = listOf(
                    Icons.Default.MailOutline to "Mensajes en tiempo real",
                    Icons.Default.Forum to "Foros de discusión por curso",
                    Icons.Default.Notifications to "Avisos y alertas importantes"
                )
            ),
            OnboardingPage(
                icon = Icons.AutoMirrored.Filled.Login,
                iconTint = AulaFelisStatusOrange,
                titulo = "Comienza ahora",
                descripcion = "Selecciona tu rol, ingresa tu DNI y contraseña proporcionados por tu institución.",
                detalles = listOf(
                    Icons.Default.Person to "Selecciona tu rol (Director, Profesor, etc.)",
                    Icons.Default.Badge to "Ingresa tu DNI de 8 dígitos",
                    Icons.Default.VpnKey to "Usa la contraseña asignada"
                )
            )
        )
    }

    val pagerState = rememberPagerState(pageCount = { pages.size })
    val scope = rememberCoroutineScope()
    val isLastPage = pagerState.currentPage == pages.size - 1

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            // Botón Omitir
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.CenterEnd
            ) {
                if (!isLastPage) {
                    TextButton(onClick = onFinish) {
                        Text("Omitir", color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Pager
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.weight(1f)
            ) { page ->
                OnboardingPageContent(pages[page])
            }

            // Indicadores + Botón
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(20.dp)
            ) {
                // Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    pages.forEachIndexed { index, _ ->
                        val isSelected = pagerState.currentPage == index
                        val width by animateDpAsState(if (isSelected) 24.dp else 8.dp, label = "dot")
                        val color by animateColorAsState(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant,
                            label = "dotColor"
                        )
                        Box(
                            modifier = Modifier
                                .height(8.dp)
                                .width(width)
                                .clip(CircleShape)
                                .background(color)
                        )
                    }
                }

                // Botón principal
                Button(
                    onClick = {
                        if (isLastPage) {
                            onFinish()
                        } else {
                            scope.launch {
                                pagerState.animateScrollToPage(pagerState.currentPage + 1)
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = MaterialTheme.shapes.medium
                ) {
                    Text(
                        if (isLastPage) "Comenzar" else "Siguiente",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    if (!isLastPage) {
                        Spacer(Modifier.width(8.dp))
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null, modifier = Modifier.size(20.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun OnboardingPageContent(page: OnboardingPage) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Ícono grande con fondo gradiente
        Box(
            modifier = Modifier
                .size(120.dp)
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            page.iconTint.copy(alpha = 0.2f),
                            page.iconTint.copy(alpha = 0.05f)
                        )
                    ),
                    shape = CircleShape
                ),
            contentAlignment = Alignment.Center
        ) {
            if (page.usarLogo) {
                Image(
                    painter = painterResource(Res.drawable.logo_aulafelis),
                    contentDescription = "AulaFelis",
                    modifier = Modifier.size(84.dp)
                )
            } else {
                Icon(
                    page.icon,
                    contentDescription = null,
                    modifier = Modifier.size(56.dp),
                    tint = page.iconTint
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        Text(
            page.titulo,
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurface
        )

        Spacer(Modifier.height(12.dp))

        Text(
            page.descripcion,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            lineHeight = 24.sp
        )

        if (page.detalles.isNotEmpty()) {
            Spacer(Modifier.height(28.dp))

            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                page.detalles.forEach { (icon, texto) ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                MaterialTheme.shapes.small
                            )
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = page.iconTint,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            texto,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
