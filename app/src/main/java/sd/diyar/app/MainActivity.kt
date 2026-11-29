package sd.diyar.app

import android.Manifest
import android.annotation.SuppressLint
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.webkit.GeolocationPermissions
import android.webkit.ValueCallback
import android.webkit.WebResourceError
import android.webkit.WebSettings
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.OnBackPressedCallback
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.webkit.WebViewAssetLoader

class MainActivity : AppCompatActivity() {

    private lateinit var web: WebView
    private val localUrl = "https://appassets.androidplatform.net/assets/index.html"
    private val remoteUrl = BuildConfig.WEB_URL
    private val remoteHost: String? = if (remoteUrl.isNotEmpty()) Uri.parse(remoteUrl).host else null
    private var fileCallback: ValueCallback<Array<Uri>>? = null
    private var geoCallback: GeolocationPermissions.Callback? = null
    private var geoOrigin: String? = null

    // "My location" button on the map
    private val askLocation =
        registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { res ->
            val ok = res.values.any { it }
            geoCallback?.invoke(geoOrigin, ok, false)
            geoCallback = null
        }

    // Photo picker for "add listing" (multiple images)
    private val pickImages =
        registerForActivityResult(ActivityResultContracts.GetMultipleContents()) { uris ->
            fileCallback?.onReceiveValue(uris.toTypedArray())
            fileCallback = null
        }

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Serves app/src/main/assets over a secure https origin so localStorage persists
        val loader = WebViewAssetLoader.Builder()
            .addPathHandler("/assets/", WebViewAssetLoader.AssetsPathHandler(this))
            .build()

        web = WebView(this)
        setContentView(web)

        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = false
            allowContentAccess = true
            setGeolocationEnabled(true)
            // always fetch the newest version of the screens when online
            if (remoteUrl.isNotEmpty()) cacheMode = WebSettings.LOAD_NO_CACHE
        }

        web.webViewClient = object : WebViewClient() {
            override fun shouldInterceptRequest(view: WebView, request: WebResourceRequest): WebResourceResponse? =
                loader.shouldInterceptRequest(request.url)

            // no internet -> fall back to the copy bundled in the app
            override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) {
                if (request.isForMainFrame && remoteHost != null && request.url.host == remoteHost) {
                    view.loadUrl(localUrl)
                }
            }

            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.host == "appassets.androidplatform.net" || url.host == remoteHost) return false
                // WhatsApp, phone calls and any outside link open in the right app
                val intent = if (url.scheme == "tel") Intent(Intent.ACTION_DIAL, url) else Intent(Intent.ACTION_VIEW, url)
                try {
                    startActivity(intent)
                } catch (e: ActivityNotFoundException) {
                    Toast.makeText(this@MainActivity, "لا يوجد تطبيق لفتح الرابط", Toast.LENGTH_SHORT).show()
                }
                return true
            }
        }

        web.webChromeClient = object : WebChromeClient() {
            override fun onGeolocationPermissionsShowPrompt(origin: String, callback: GeolocationPermissions.Callback) {
                geoOrigin = origin
                geoCallback = callback
                askLocation.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
            }

            override fun onShowFileChooser(
                view: WebView,
                callback: ValueCallback<Array<Uri>>,
                params: FileChooserParams
            ): Boolean {
                fileCallback?.onReceiveValue(null)
                fileCallback = callback
                // photos or video, depending on what the page asked for
                pickImages.launch(params.acceptTypes.firstOrNull { it.isNotBlank() } ?: "*/*")
                return true
            }
        }

        // Back button: close the open sheet / return to home first, then exit
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                web.evaluateJavascript("window.diyarBack && window.diyarBack()") { handled ->
                    if (handled != "true") {
                        isEnabled = false
                        onBackPressedDispatcher.onBackPressed()
                        isEnabled = true
                    }
                }
            }
        })

        if (savedInstanceState != null) web.restoreState(savedInstanceState)
        else web.loadUrl(freshUrl())
    }

    // add a changing number so phones never get an old cached copy of the screens
    private fun freshUrl(): String =
        if (remoteUrl.isEmpty()) localUrl
        else remoteUrl + (if (remoteUrl.contains("?")) "&" else "?") + "t=" + System.currentTimeMillis()

    private var pausedAt = 0L

    override fun onPause() {
        super.onPause()
        pausedAt = System.currentTimeMillis()
    }

    // back after 10+ minutes away -> load the newest version
    override fun onResume() {
        super.onResume()
        if (pausedAt > 0 && remoteUrl.isNotEmpty() && System.currentTimeMillis() - pausedAt > 10 * 60 * 1000) {
            web.loadUrl(freshUrl())
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        web.saveState(outState)
    }
}
