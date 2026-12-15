package com.aulafelis.app.data.network.serialization

import kotlinx.serialization.json.Json

/**
 * Configuración de kotlinx.serialization para hablar con el backend de AulaFelis.
 *
 * Gson perdona en silencio casi cualquier desviación del contrato; kotlinx no. Cada opción de
 * aquí existe para acercar el comportamiento al de Gson **donde eso es correcto**, sin heredar
 * los casos en los que callar era un error.
 *
 * - [Json.ignoreUnknownKeys]: el backend añade campos sin avisar. Sin esto, cada campo nuevo
 *   rompería la pantalla que lo recibe. Gson ya los ignora.
 * - [Json.coerceInputValues]: si llega `null` en una propiedad no nulable **que tiene default**,
 *   se usa el default en vez de lanzar. Es el caso frecuente de los contadores (`total: Int = 0`)
 *   que el backend manda como `null` cuando no hay datos.
 * - [Json.explicitNulls] `= false`: al serializar no se escriben las propiedades nulas, igual
 *   que Gson. Importa en los requests: mandar `"campo": null` no es lo mismo que omitirlo para
 *   los endpoints de actualización parcial.
 * - `isLenient` se queda en `false` a propósito: aceptar JSON malformado (comillas ausentes,
 *   etc.) escondería errores reales del backend sin ganar nada.
 *
 * ### Diferencia que NO se puede eliminar
 *
 * Si el backend manda `null` —u omite— una propiedad no nulable **sin default**, kotlinx lanza
 * y Gson escribía `null` violando el tipo de Kotlin. Hay 591 propiedades así en los DTOs. El
 * comportamiento de Gson no era mejor: convertía un dato faltante en un `NullPointerException`
 * más adelante, lejos de la causa. Aquí falla en el borde de red, donde se puede atribuir.
 */
val AulaFelisJson: Json = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
    explicitNulls = false
}
