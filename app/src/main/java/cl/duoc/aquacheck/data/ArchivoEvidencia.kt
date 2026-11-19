package cl.duoc.aquacheck.data

import android.content.ContentResolver
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import androidx.core.content.FileProvider
import java.io.File
import java.io.IOException

const val LIMITE_EVIDENCIA_BYTES = 8L * 1024 * 1024

fun crearFotoEvidencia(contexto: Context, extension: String = ".jpg"): Pair<File, Uri> {
    val carpeta = File(contexto.filesDir, "evidencias").apply { mkdirs() }
    val archivo = File.createTempFile("EA4_", extension, carpeta)
    return archivo to FileProvider.getUriForFile(contexto, "${contexto.packageName}.fileprovider", archivo)
}

fun importarFotoEvidencia(contexto: Context, origen: Uri): Uri {
    val resolver = contexto.contentResolver
    val limites = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, limites) }
    if (limites.outWidth <= 0 || limites.outHeight <= 0) {
        throw IOException("No se pudo abrir la imagen.")
    }
    val opciones = BitmapFactory.Options().apply {
        inSampleSize = 1
        while (maxOf(limites.outWidth, limites.outHeight) / inSampleSize > 3200) inSampleSize *= 2
    }
    val imagen = resolver.openInputStream(origen)?.use { BitmapFactory.decodeStream(it, null, opciones) }
        ?: throw IOException("No se pudo leer la imagen.")
    val proporcion = minOf(1f, 1600f / maxOf(imagen.width, imagen.height))
    val matriz = orientacion(resolver, origen).apply { postScale(proporcion, proporcion) }
    val final = Bitmap.createBitmap(imagen, 0, 0, imagen.width, imagen.height, matriz, true)
    val (archivo, uri) = crearFotoEvidencia(contexto)
    try {
        archivo.outputStream().use {
            if (!final.compress(Bitmap.CompressFormat.JPEG, 84, it)) {
                throw IOException("No se pudo guardar la imagen.")
            }
        }
        if (archivo.length() !in 1..LIMITE_EVIDENCIA_BYTES) throw IOException("La imagen supera 8 MB.")
        return uri
    } catch (error: Exception) {
        archivo.delete()
        throw error
    } finally {
        if (final !== imagen) final.recycle()
        imagen.recycle()
    }
}

private fun orientacion(resolver: ContentResolver, uri: Uri): Matrix {
    val valor = runCatching {
        resolver.openInputStream(uri)?.use {
            ExifInterface(it).getAttributeInt(ExifInterface.TAG_ORIENTATION, ExifInterface.ORIENTATION_NORMAL)
        }
    }.getOrNull()
    return Matrix().apply {
        when (valor) {
            ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> setScale(-1f, 1f)
            ExifInterface.ORIENTATION_ROTATE_180 -> setRotate(180f)
            ExifInterface.ORIENTATION_FLIP_VERTICAL -> setScale(1f, -1f)
            ExifInterface.ORIENTATION_TRANSPOSE -> {
                setRotate(90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_90 -> setRotate(90f)
            ExifInterface.ORIENTATION_TRANSVERSE -> {
                setRotate(-90f)
                postScale(-1f, 1f)
            }
            ExifInterface.ORIENTATION_ROTATE_270 -> setRotate(-90f)
        }
    }
}
