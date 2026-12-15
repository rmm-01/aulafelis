package com.aulafelis.app.domain.model

/**
 * INV-S10/S11 — espejo de `Helpers/Security/PasswordPolicy` del backend: mínimo 6 caracteres y
 * guardada en MAYÚSCULAS (el backend normaliza al crear, cambiar o recuperar; el login compara tal
 * cual). Los campos de contraseña nueva la pasan a mayúsculas mientras se escribe, para que el
 * usuario vea la contraseña con la que va a tener que entrar.
 */
object PoliticaContrasena {
    const val MIN = 6
    const val MAX = 100
    const val AYUDA = "Mínimo $MIN caracteres. Se guarda en MAYÚSCULAS."

    fun normalizar(texto: String): String = texto.uppercase()

    /** Mensaje de error, o null si es válida. */
    fun validar(contrasena: String): String? = when {
        contrasena.length < MIN -> "La contraseña debe tener al menos $MIN caracteres"
        contrasena.length > MAX -> "La contraseña no puede superar los $MAX caracteres"
        else -> null
    }
}
