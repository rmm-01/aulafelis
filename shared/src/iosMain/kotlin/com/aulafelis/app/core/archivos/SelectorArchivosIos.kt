package com.aulafelis.app.core.archivos

/**
 * Andamiaje de la fase 6: pedirle un archivo al usuario.
 *
 * **Implementación real**: `UIDocumentPickerViewController` para [elegirDocumento] y
 * `UIImagePickerController` (o `PHPickerViewController` si solo se quiere galería) para
 * [tomarFoto]. Ambos necesitan un `UIViewController` desde el que presentarse: la vía habitual es
 * pasarle al constructor el que devuelve `MainViewController()`.
 *
 * **Esta no va por Koin**, igual que en Android: se provee por `LocalSelectorArchivos` desde la
 * composición. El motivo en Android es que el selector es un `ActivityResultLauncher` que hay que
 * registrar durante la composición; en iOS la razón es distinta pero lleva al mismo sitio —
 * necesita el controlador que está presentando la UI, que un contenedor de dependencias no conoce.
 *
 * Dos cosas que no están en el lado Android:
 *
 * 1. **`Info.plist`**: sin `NSCameraUsageDescription` la app **crashea** al abrir la cámara, no
 *    muestra un error. Para la galería, `NSPhotoLibraryUsageDescription`.
 * 2. **El `mimeType` no sirve tal cual**: `UIDocumentPicker` filtra por `UTType`, no por MIME. Hay
 *    que convertir con `UTType.typeWithMIMEType(...)`. Las pantallas que lo llaman pasan un solo
 *    tipo (`ContenidoCursoScreen` y `PermisosSaludScreen`), no una lista.
 */
class SelectorArchivosIos : SelectorArchivos {

    override fun elegirDocumento(mimeType: String, onElegido: (ArchivoElegido) -> Unit) =
        TODO("Fase 6: UIDocumentPickerViewController; llamar a onElegido solo si hubo archivo")

    override fun tomarFoto(onTomada: (ArchivoElegido) -> Unit) =
        TODO("Fase 6: UIImagePickerController con sourceType = Camera")
}
