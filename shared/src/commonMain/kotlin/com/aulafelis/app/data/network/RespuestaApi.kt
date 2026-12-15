package com.aulafelis.app.data.network

/**
 * Reemplazo multiplataforma de `retrofit2.Response`.
 *
 * Conserva a propósito los **nombres** de la API de Retrofit (`isSuccessful`, `body()`, `code()`):
 * los ViewModels obtienen este tipo por inferencia y nunca lo importan, así que mantener la forma
 * permite convertir un módulo de red sin tocar sus consumidores. Es una deuda deliberada y
 * acotada — cuando los 262 endpoints estén convertidos se puede renombrar de una vez.
 *
 * La diferencia real está en [errorBody], que aquí es un `String?` ya leído. En Retrofit era un
 * `ResponseBody` consumible una sola vez: leerlo dos veces devolvía vacío en silencio, y esa
 * trampa no vale la pena replicarla.
 */
class RespuestaApi<out T> private constructor(
    private val codigo: Int,
    private val cuerpo: T?,
    val errorBody: String?,
) {
    val isSuccessful: Boolean get() = codigo in 200..299

    fun body(): T? = cuerpo

    fun code(): Int = codigo

    companion object {
        fun <T> exito(cuerpo: T, codigo: Int = 200): RespuestaApi<T> =
            RespuestaApi(codigo, cuerpo, null)

        fun <T> error(codigo: Int, cuerpo: String? = null): RespuestaApi<T> =
            RespuestaApi(codigo, null, cuerpo)
    }
}
