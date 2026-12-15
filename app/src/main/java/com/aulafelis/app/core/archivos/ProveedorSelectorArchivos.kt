package com.aulafelis.app.core.archivos

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import com.aulafelis.app.core.util.DateFormatters
import java.io.File

/**
 * Provee la cara Android de [SelectorArchivos] a toda la UI que quede debajo.
 *
 * Los tres `rememberLauncherForActivityResult` estaban repetidos dentro de PermisosSalud y
 * ContenidoCurso; al bajar esas pantallas a `commonMain` se centralizan aqui.
 *
 * El callback pendiente se guarda en una variable y no en `remember { mutableStateOf(...) }`
 * a proposito: guardarlo no debe recomponer nada, y entre `launch()` y el resultado no hay
 * ningun estado que la UI tenga que observar.
 */
@Composable
fun ProveedorSelectorArchivos(content: @Composable () -> Unit) {
    val context = LocalContext.current

    // El callback de la llamada en curso. Solo hay una a la vez: el selector es modal.
    val pendiente = remember { arrayOfNulls<((ArchivoElegido) -> Unit)>(1) }
    // El destino de la foto, que hay que decidir *antes* de lanzar la camara.
    val destinoFoto = remember { arrayOfNulls<Uri>(1) }

    val selectorDocumento = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        val cb = pendiente[0]; pendiente[0] = null
        if (uri != null) {
            cb?.invoke(ArchivoElegido(ArchivoRef(uri.toString()), uri.lastPathSegment ?: "documento"))
        }
    }

    val camara = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        val cb = pendiente[0]; pendiente[0] = null
        val destino = destinoFoto[0]; destinoFoto[0] = null
        if (ok && destino != null) {
            cb?.invoke(
                ArchivoElegido(ArchivoRef(destino.toString()), "foto_${DateFormatters.selloArchivo()}.jpg")
            )
        }
    }

    fun lanzarCamara() {
        val archivo = File(context.cacheDir, "justif_${System.currentTimeMillis()}.jpg")
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", archivo)
        destinoFoto[0] = uri
        camara.launch(uri)
    }

    val permisoCamara = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { concedido ->
        if (concedido) lanzarCamara() else pendiente[0] = null
    }

    val selector = remember {
        object : SelectorArchivos {
            override fun elegirDocumento(mimeType: String, onElegido: (ArchivoElegido) -> Unit) {
                pendiente[0] = onElegido
                selectorDocumento.launch(mimeType)
            }

            override fun tomarFoto(onTomada: (ArchivoElegido) -> Unit) {
                pendiente[0] = onTomada
                val tienePermiso = ContextCompat.checkSelfPermission(
                    context, Manifest.permission.CAMERA
                ) == PackageManager.PERMISSION_GRANTED
                if (tienePermiso) lanzarCamara() else permisoCamara.launch(Manifest.permission.CAMERA)
            }
        }
    }

    CompositionLocalProvider(LocalSelectorArchivos provides selector, content = content)
}
