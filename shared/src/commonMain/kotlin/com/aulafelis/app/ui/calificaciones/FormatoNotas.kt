package com.aulafelis.app.ui.calificaciones

import com.aulafelis.app.core.util.aDecimales
import com.aulafelis.app.data.network.dto.calificaciones.CalificacionConMiNotaDto
import com.aulafelis.app.data.network.dto.calificaciones.PromedioPeriodoDto
import com.aulafelis.app.data.network.dto.calificaciones.PromediosDto
import com.aulafelis.app.data.network.dto.configuracion.ConfiguracionCalificacionListDto
import kotlin.math.floor

// Presentación de notas del estudiante, en paridad con la web (`createGradeScale`,
// `getRotuloParcial`, `notaPresentada`). Solo formato: los promedios los calcula el backend.

const val SIN_CALIFICAR = "Sin calificar aún"

/**
 * INV-U06/INV-C13: en escala literal muestra la letra cuyo rango contiene la nota redondeada
 * (mitad hacia arriba, como `Math.round` de JS); si cae en un hueco de la escala, o la escala es
 * vigesimal, muestra la nota con un decimal.
 */
fun formatearNota(nota: Double, escala: ConfiguracionCalificacionListDto?): String {
    if (escala?.tipoCalificacion == "LITERAL" && escala.literales.isNotEmpty()) {
        val entero = floor(nota + 0.5)
        escala.literales.sortedBy { it.orden }.firstOrNull { l ->
            val min = l.notaMinima
            val max = l.notaMaxima
            min != null && max != null && entero >= min && entero <= max
        }?.let { return it.letra }
    }
    return nota.aDecimales(1)
}

/** "Parcial · X % evaluado" mientras falte peso por calificar; null al 100 %. */
fun rotuloParcial(cobertura: Int): String? =
    if (cobertura < 100) "Parcial · $cobertura % evaluado" else null

/** INV-C12: la nota del estudiante, o 0 si la evaluación venció sin nota. Null = aún sin calificar. */
fun notaPresentada(e: CalificacionConMiNotaDto): Double? = e.nota ?: if (e.vencida) 0.0 else null

/** Lo que se pinta como promedio: [valor] null = sin cifra (se muestra [rotulo] solo). */
data class PromedioMostrado(val valor: Double?, val rotulo: String?)

/**
 * Promedio del curso (INV-C12). Con cobertura 0 no se muestra cifra: un 0 se leería como
 * desaprobado cuando en realidad no hay nada calificado. Sin el campo (backend viejo), `general`.
 */
fun promedioCurso(p: PromediosDto): PromedioMostrado =
    promedioMostrado(p.coberturaEvaluada, p.promedioParcial, p.general)

fun promedioPeriodo(p: PromedioPeriodoDto): PromedioMostrado =
    promedioMostrado(p.coberturaEvaluada, p.promedioParcial, p.promedio)

private fun promedioMostrado(cobertura: Int?, parcial: Double?, general: Double?): PromedioMostrado = when {
    cobertura == null -> PromedioMostrado(general, null)
    cobertura == 0 || parcial == null -> PromedioMostrado(null, SIN_CALIFICAR)
    else -> PromedioMostrado(parcial, rotuloParcial(cobertura))
}
