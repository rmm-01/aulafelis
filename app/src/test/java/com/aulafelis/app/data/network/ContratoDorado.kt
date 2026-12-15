package com.aulafelis.app.data.network

/**
 * Lectura de `test/resources/contrato-http.txt`, el contrato HTTP congelado antes de migrar.
 *
 * El archivo se generó leyendo las anotaciones de Retrofit (`scripts/contrato-http.awk`) cuando
 * Retrofit todavía existía. Ahora que ya no queda, sigue siendo la referencia: describe qué
 * requests mandaba la app que está en producción, que es exactamente lo que la versión Ktor no
 * debe cambiar. Lo comprueba `ContratoKtorTest`.
 *
 * Si un cambio de endpoint es intencional, hay que editar el dorado a mano y decir por qué.
 */
object ContratoDorado {

    const val TOTAL_ENDPOINTS = 295

    data class Linea(val verbo: String, val ruta: String, val partes: List<String>)

    fun leer(): Map<String, Linea> =
        checkNotNull(javaClass.classLoader.getResourceAsStream("contrato-http.txt")) {
            "Falta test/resources/contrato-http.txt"
        }.bufferedReader().readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") }
            .associate { linea ->
                val campos = linea.split("\t")
                campos[0] to Linea(
                    verbo = campos[1],
                    ruta = campos[2],
                    // `PART*:` es el nombre del parámetro Kotlin de un @Part sin nombre de
                    // form-field; no es observable ni por reflexión ni en la request.
                    partes = campos[3].substringBefore("->").trim()
                        .split(" ")
                        .filter { it.isNotBlank() && !it.startsWith("PART*:") },
                )
            }

    fun de(interfaz: String): Map<String, Linea> =
        leer().filterKeys { it.substringBefore('.') == interfaz }
}
