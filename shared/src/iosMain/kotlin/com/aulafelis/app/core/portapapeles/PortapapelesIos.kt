package com.aulafelis.app.core.portapapeles

/**
 * Andamiaje de la fase 6.
 *
 * **Implementación real**: una línea,
 * `UIPasteboard.generalPasteboard.string = texto` (`platform.UIKit.UIPasteboard`).
 *
 * Lo usa `SesionesScreen` para copiar los códigos de respaldo. Que sea trivial no lo hace
 * opcional: si esto no funciona, el usuario pierde los códigos y no puede recuperar la cuenta.
 */
class PortapapelesIos : Portapapeles {
    override fun copiar(texto: String) {
        TODO("Fase 6: UIPasteboard.generalPasteboard.string = texto")
    }
}
