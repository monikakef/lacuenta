package es.fran.lacuenta

import android.annotation.SuppressLint
import android.os.Bundle
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader
import java.io.File

/**
 * Carcasa nativa de "La cuenta".
 *
 * La app web no se sirve con file:// sino por un dominio https interno
 * (appassets.androidplatform.net). Así el origen no cambia nunca y lo que
 * guarda la app (jugadores, partida en curso) sobrevive a las actualizaciones.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(estado: Bundle?) {
        super.onCreate(estado)

        // Es un juego de mesa: la pantalla no se apaga sola durante la partida.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val carpeta = File(filesDir, CARPETA_WEB).apply { mkdirs() }

        val cargador = WebViewAssetLoader.Builder()
            .setDomain(DOMINIO)
            .addPathHandler("/web/", WebViewAssetLoader.InternalStoragePathHandler(this, carpeta))
            .addPathHandler("/base/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this)
        web.layoutParams = ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
        )
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
        }
        web.setBackgroundColor(0xFF160F0D.toInt())
        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(
                vista: WebView, peticion: WebResourceRequest
            ): WebResourceResponse? = cargador.shouldInterceptRequest(peticion.url)
        }

        cargar(carpeta)

        // El botón Atrás cierra primero la hoja que haya abierta.
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("(window.alVolver && window.alVolver()) ? 1 : 0") { r ->
                    if (r?.trim('"') != "1") {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                    }
                }
            }
        })

        buscarActualizacion(carpeta)
    }

    private fun cargar(carpeta: File) {
        val descargada = File(carpeta, "index.html").isFile
        val ruta = if (descargada) "web" else "base/web"
        web.loadUrl("https://$DOMINIO/$ruta/index.html")
    }

    private fun buscarActualizacion(carpeta: File) {
        Actualizador.comprobar(this, BuildConfig.NATIVO) { nueva ->
            if (nueva != null) runOnUiThread {
                Toast.makeText(this, "Actualizada a la versión $nueva", Toast.LENGTH_SHORT).show()
                cargar(carpeta)
            }
        }
    }

    companion object {
        const val DOMINIO = "appassets.androidplatform.net"
        const val CARPETA_WEB = "web"
    }
}
