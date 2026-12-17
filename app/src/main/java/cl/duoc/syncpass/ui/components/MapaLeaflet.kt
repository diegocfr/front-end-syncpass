package cl.duoc.syncpass.ui.components

import android.annotation.SuppressLint
import android.view.ViewGroup
import android.webkit.JavascriptInterface
import android.webkit.WebView
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

// Mapa hecho con Leaflet (libreria de JavaScript) dentro de un WebView.
// Los mapas vienen de OpenStreetMap, asi que necesita internet.
// Si se pasa onElegir, al tocar el mapa se devuelve la latitud y longitud tocada.
@SuppressLint("SetJavaScriptEnabled")
@Composable
fun MapaLeaflet(
    latitud: Double,
    longitud: Double,
    radioMetros: Int,
    modifier: Modifier = Modifier,
    onElegir: ((Double, Double) -> Unit)? = null
) {
    val html = """
        <!DOCTYPE html>
        <html>
        <head>
          <meta name="viewport" content="width=device-width, initial-scale=1.0">
          <link rel="stylesheet" href="https://unpkg.com/leaflet@1.9.4/dist/leaflet.css">
          <script src="https://unpkg.com/leaflet@1.9.4/dist/leaflet.js"></script>
          <style> html, body, #mapa { height: 100%; margin: 0; } </style>
        </head>
        <body>
          <div id="mapa"></div>
          <script>
            var mapa = L.map('mapa').setView([$latitud, $longitud], 16);
            L.tileLayer('https://tile.openstreetmap.org/{z}/{x}/{y}.png', {
              maxZoom: 19,
              attribution: '&copy; OpenStreetMap'
            }).addTo(mapa);
            L.marker([$latitud, $longitud]).addTo(mapa);
            L.circle([$latitud, $longitud], { radius: $radioMetros }).addTo(mapa);
            mapa.on('click', function (e) {
              if (window.Android) Android.elegir(e.latlng.lat, e.latlng.lng);
            });
          </script>
        </body>
        </html>
    """.trimIndent()

    AndroidView(
        modifier = modifier.fillMaxWidth().height(250.dp),
        factory = { contexto ->
            WebView(contexto).apply {
                // que el WebView ocupe todo el espacio, si no el mapa queda con alto 0
                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                settings.javaScriptEnabled = true
                if (onElegir != null) {
                    addJavascriptInterface(object {
                        @JavascriptInterface
                        fun elegir(lat: Double, lon: Double) {
                            // se vuelve al hilo principal para cambiar el estado de la pantalla
                            post { onElegir(lat, lon) }
                        }
                    }, "Android")
                }
            }
        },
        update = { webView ->
            // solo se recarga si cambiaron los datos, para que no parpadee
            if (webView.tag != html) {
                webView.tag = html
                webView.loadDataWithBaseURL("https://syncpass.app/", html, "text/html", "UTF-8", null)
            }
        }
    )
}
