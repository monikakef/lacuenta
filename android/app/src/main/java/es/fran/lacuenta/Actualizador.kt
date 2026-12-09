package es.fran.lacuenta

import android.content.Context
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import java.util.zip.ZipInputStream

/**
 * Comprueba si hay una versión nueva de la app web publicada en el repositorio
 * y la instala. Igual que en Cesta Mixta: el APK casi nunca cambia, lo que se
 * actualiza es el bundle.
 *
 * Si algo falla (sin conexión, descarga a medias, checksum que no cuadra) no
 * toca nada y se sigue usando la versión que ya estaba.
 */
object Actualizador {

    private const val BASE =
        "https://raw.githubusercontent.com/monikakef/lacuenta/main/app/"
    private const val PREFS = "actualizaciones"
    private const val CLAVE_VERSION = "version"

    /** Devuelve la versión instalada, o null si no se ha actualizado nada. */
    fun comprobar(ctx: Context, nativo: Int, alTerminar: (String?) -> Unit) {
        Thread {
            var instalada: String? = null
            try {
                instalada = intentar(ctx, nativo)
            } catch (e: Exception) {
                // Sin conexión o repositorio inaccesible: se deja como está.
            }
            alTerminar(instalada)
        }.start()
    }

    private fun intentar(ctx: Context, nativo: Int): String? {
        val info = JSONObject(descargarTexto(BASE + "version.json"))
        val version = info.getString("version")
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        if (version == prefs.getString(CLAVE_VERSION, null)) return null
        // El bundle necesita una carcasa más nueva: hay que instalar otro APK.
        if (info.optInt("nativo", 1) > nativo) return null

        val bytes = descargarBytes(BASE + info.getString("archivo"))
        if (sha256(bytes) != info.getString("checksum").lowercase()) return null

        val temporal = File(ctx.filesDir, "web-nueva")
        temporal.deleteRecursively()
        temporal.mkdirs()
        descomprimir(bytes, temporal)
        if (!File(temporal, "index.html").isFile) {
            temporal.deleteRecursively()
            return null
        }

        val definitiva = File(ctx.filesDir, MainActivity.CARPETA_WEB)
        definitiva.deleteRecursively()
        if (!temporal.renameTo(definitiva)) {
            temporal.deleteRecursively()
            return null
        }

        prefs.edit().putString(CLAVE_VERSION, version).apply()
        return version
    }

    private fun abrir(url: String): HttpURLConnection =
        (URL(url).openConnection() as HttpURLConnection).apply {
            connectTimeout = 10_000
            readTimeout = 20_000
            instanceFollowRedirects = true
        }

    private fun descargarTexto(url: String): String {
        val c = abrir(url)
        try {
            if (c.responseCode != 200) throw Exception("HTTP ${c.responseCode}")
            return c.inputStream.bufferedReader().readText()
        } finally { c.disconnect() }
    }

    private fun descargarBytes(url: String): ByteArray {
        val c = abrir(url)
        try {
            if (c.responseCode != 200) throw Exception("HTTP ${c.responseCode}")
            return c.inputStream.readBytes()
        } finally { c.disconnect() }
    }

    private fun sha256(datos: ByteArray): String =
        MessageDigest.getInstance("SHA-256").digest(datos)
            .joinToString("") { "%02x".format(it) }

    private fun descomprimir(zip: ByteArray, destino: File) {
        val raiz = destino.canonicalPath + File.separator
        ZipInputStream(zip.inputStream()).use { z ->
            while (true) {
                val entrada = z.nextEntry ?: break
                val salida = File(destino, entrada.name)
                // Un zip no puede escribir fuera de su carpeta.
                if (!salida.canonicalPath.startsWith(raiz)) throw Exception("ruta no válida")
                if (entrada.isDirectory) {
                    salida.mkdirs()
                } else {
                    salida.parentFile?.mkdirs()
                    salida.outputStream().use { z.copyTo(it) }
                }
                z.closeEntry()
            }
        }
    }
}
