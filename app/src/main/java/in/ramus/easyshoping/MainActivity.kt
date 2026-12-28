
package com.ramus.easyshoping

import android.Manifest
import android.annotation.SuppressLint
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.WindowInsets
import android.webkit.CookieManager
import android.webkit.DownloadListener
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.io.OutputStreamWriter
import java.util.concurrent.Executors
import android.webkit.CookieManager

import com.google.firebase.messaging.FirebaseMessaging

class MainActivity : Activity() {

    companion object {
        private const val HOME_URL =
            "https://ramusdiagnostics.in/ecommerce/index.php"
        
        private var fcmToken: String? = null

private val networkExecutor = Executors.newSingleThreadExecutor()

private val tokenApiUrl =
    "https://ramusdiagnostics.in/ecommerce/api/register_device_token.php"

        private const val FILE_CHOOSER_REQUEST = 1001

        private const val NOTIFICATION_PERMISSION_REQUEST = 2001

        private const val STATUS_COLOR = 0xFF121A20.toInt()

        private const val TAG = "EasyShopingFCM"
    }

    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar
    private lateinit var errorLayout: LinearLayout

    private var fileChooserCallback: ValueCallback<Array<Uri>>? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Status bar and navigation bar styling
        window.statusBarColor = STATUS_COLOR
        window.navigationBarColor = STATUS_COLOR

        // White system icons on dark background
        window.decorView.systemUiVisibility = 0

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(STATUS_COLOR)

            layoutParams = ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT
            )
        }

        // Progress bar
        progressBar = ProgressBar(
            this,
            null,
            android.R.attr.progressBarStyleHorizontal
        ).apply {
            max = 100
            visibility = View.GONE
        }

        root.addView(
            progressBar,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                dp(3)
            )
        )

        // WebView
        webView = WebView(this).apply {
            setBackgroundColor(Color.WHITE)
        }

        root.addView(
            webView,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        // Internet error layout
        errorLayout = createErrorLayout()
        errorLayout.visibility = View.GONE

        root.addView(
            errorLayout,
            LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        )

        setContentView(root)

        // Handle Android system bar insets
        root.setOnApplyWindowInsetsListener { view, insets ->

            val topInset: Int
            val bottomInset: Int

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {

                val systemBars = insets.getInsets(
                    WindowInsets.Type.statusBars() or
                        WindowInsets.Type.navigationBars()
                )

                topInset = systemBars.top
                bottomInset = systemBars.bottom

            } else {

                @Suppress("DEPRECATION")
                val oldInsets = insets

                @Suppress("DEPRECATION")
                topInset = oldInsets.systemWindowInsetTop

                @Suppress("DEPRECATION")
                bottomInset = oldInsets.systemWindowInsetBottom
            }

            view.setPadding(
                0,
                topInset,
                0,
                bottomInset
            )

            insets
        }

        root.requestApplyInsets()

        // Cookies
        CookieManager.getInstance().setAcceptCookie(true)

        CookieManager.getInstance()
            .setAcceptThirdPartyCookies(webView, true)

        // WebView settings
        webView.settings.apply {

            javaScriptEnabled = true
            domStorageEnabled = true
            databaseEnabled = true

            loadsImagesAutomatically = true

            useWideViewPort = true
            loadWithOverviewMode = true

            cacheMode = WebSettings.LOAD_DEFAULT

            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)

            allowFileAccess = false
            allowContentAccess = true

            mixedContentMode =
                WebSettings.MIXED_CONTENT_NEVER_ALLOW
        }

        // WebView navigation
        webView.webViewClient = object : WebViewClient() {

            override fun shouldOverrideUrlLoading(
                view: WebView,
                request: WebResourceRequest
            ): Boolean {

                val uri = request.url
                val scheme = uri.scheme ?: return true
                val host = uri.host?.lowercase() ?: ""

                if (
                    scheme == "https" &&
                    (
                        host == "ramusdiagnostics.in" ||
                        host == "www.ramusdiagnostics.in"
                    )
                ) {
                    return false
                }

                if (scheme == "http" || scheme == "https") {
                    openExternal(uri)
                    return true
                }

                return true
            }

            override fun onPageStarted(
                view: WebView,
                url: String,
                favicon: android.graphics.Bitmap?
            ) {
                progressBar.visibility = View.VISIBLE
                errorLayout.visibility = View.GONE
                webView.visibility = View.VISIBLE
            }

        override fun onPageFinished(
    view: WebView,
    url: String
) {
    progressBar.visibility = View.GONE

    CookieManager.getInstance().flush()

    registerTokenWithWebsite()
}

            override fun onReceivedError(
                view: WebView,
                request: WebResourceRequest,
                error: WebResourceError
            ) {
                if (request.isForMainFrame) {
                    showError()
                }
            }
        }

        // File upload and loading progress
        webView.webChromeClient = object : WebChromeClient() {

            override fun onProgressChanged(
                view: WebView,
                newProgress: Int
            ) {
                progressBar.progress = newProgress

                progressBar.visibility =
                    if (newProgress >= 100) {
                        View.GONE
                    } else {
                        View.VISIBLE
                    }
            }

            override fun onShowFileChooser(
                webView: WebView,
                filePathCallback: ValueCallback<Array<Uri>>,
                fileChooserParams: FileChooserParams
            ): Boolean {

                fileChooserCallback?.onReceiveValue(null)

                fileChooserCallback = filePathCallback

                return try {

                    startActivityForResult(
                        fileChooserParams.createIntent(),
                        FILE_CHOOSER_REQUEST
                    )

                    true

                } catch (e: ActivityNotFoundException) {

                    fileChooserCallback = null

                    Toast.makeText(
                        this@MainActivity,
                        "No file picker app found",
                        Toast.LENGTH_SHORT
                    ).show()

                    false
                }
            }
        }

        // Download handling
        webView.setDownloadListener(
            DownloadListener { url, _, _, _, _ ->
                openExternal(Uri.parse(url))
            }
        )

        // Firebase Push Notification Setup
        setupFirebaseNotifications()

        // Restore or load website
        if (savedInstanceState != null) {

            val restored = webView.restoreState(savedInstanceState)

            if (restored == null) {
                loadHome()
            }

        } else {
            loadHome()
        }
    }

    // Firebase notification permission and FCM token
private fun setupFirebaseNotifications() {

    if (Build.VERSION.SDK_INT >= 33) {

        if (
            checkSelfPermission(
                Manifest.permission.POST_NOTIFICATIONS
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            requestPermissions(
                arrayOf(Manifest.permission.POST_NOTIFICATIONS),
                NOTIFICATION_PERMISSION_REQUEST
            )
        }
    }

    FirebaseMessaging.getInstance().token
        .addOnCompleteListener { task ->

            if (!task.isSuccessful) {
                Log.e(TAG, "FCM token retrieval failed", task.exception)
                return@addOnCompleteListener
            }

            fcmToken = task.result

            Log.d(TAG, "FCM token retrieved successfully")

            if (::webView.isInitialized) {
                registerTokenWithWebsite()
            }
        }
}

private fun registerTokenWithWebsite() {

    val token = fcmToken ?: return

    val currentUrl = webView.url ?: return

    val uri = Uri.parse(currentUrl)

    if (
        uri.scheme != "https" ||
        uri.host !in listOf(
            "ramusdiagnostics.in",
            "www.ramusdiagnostics.in"
        )
    ) {
        return
    }

    val cookie = CookieManager.getInstance()
        .getCookie(currentUrl) ?: return

    networkExecutor.execute {

        var connection: HttpURLConnection? = null

        try {

            connection = URL(tokenApiUrl)
                .openConnection() as HttpURLConnection

            connection.requestMethod = "POST"
            connection.connectTimeout = 15000
            connection.readTimeout = 15000
            connection.doOutput = true

            connection.setRequestProperty(
                "Content-Type",
                "application/json"
            )

            connection.setRequestProperty(
                "X-EasyShoping-App",
                "1"
            )

            connection.setRequestProperty(
                "Cookie",
                cookie
            )

            val json = JSONObject()
            json.put("token", token)

            OutputStreamWriter(
                connection.outputStream,
                Charsets.UTF_8
            ).use {
                it.write(json.toString())
            }

            val responseCode = connection.responseCode

            val responseStream =
                if (responseCode in 200..299) {
                    connection.inputStream
                } else {
                    connection.errorStream
                }

            val response = responseStream?.bufferedReader()
                ?.use { it.readText() } ?: ""

            Log.d(TAG, "Token registration HTTP: $responseCode")
            Log.d(TAG, "Token registration response: $response")

        } catch (e: Exception) {

            Log.e(TAG, "Token registration failed", e)

        } finally {

            connection?.disconnect()
        }
    }
}

    private fun createErrorLayout(): LinearLayout {

        return LinearLayout(this).apply {

            orientation = LinearLayout.VERTICAL

            gravity = android.view.Gravity.CENTER

            setBackgroundColor(Color.WHITE)

            setPadding(
                dp(24),
                dp(24),
                dp(24),
                dp(24)
            )

            addView(
                TextView(this@MainActivity).apply {

                    text =
                        "No internet connection or website unavailable."

                    textSize = 18f

                    gravity = android.view.Gravity.CENTER
                }
            )

            addView(
                Button(this@MainActivity).apply {

                    text = "Try Again"

                    setOnClickListener {
                        loadHome()
                    }
                }
            )
        }
    }

    private fun loadHome() {

        if (isOnline()) {

            errorLayout.visibility = View.GONE

            webView.visibility = View.VISIBLE

            webView.loadUrl(HOME_URL)

        } else {

            showError()
        }
    }

    private fun showError() {

        progressBar.visibility = View.GONE

        webView.visibility = View.GONE

        errorLayout.visibility = View.VISIBLE
    }

    private fun isOnline(): Boolean {

        val manager =
            getSystemService(CONNECTIVITY_SERVICE)
                as ConnectivityManager

        val network = manager.activeNetwork ?: return false

        val capabilities =
            manager.getNetworkCapabilities(network) ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_INTERNET
        )
    }

    private fun openExternal(uri: Uri) {

        try {

            startActivity(
                Intent(Intent.ACTION_VIEW, uri)
            )

        } catch (_: ActivityNotFoundException) {

            Toast.makeText(
                this,
                "Unable to open this link",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    @Deprecated("Deprecated Android API; retained for compatibility")
    override fun onActivityResult(
        requestCode: Int,
        resultCode: Int,
        data: Intent?
    ) {

        super.onActivityResult(
            requestCode,
            resultCode,
            data
        )

        if (requestCode == FILE_CHOOSER_REQUEST) {

            val result =
                if (resultCode == RESULT_OK && data != null) {

                    WebChromeClient.FileChooserParams.parseResult(
                        resultCode,
                        data
                    )

                } else {
                    null
                }

            fileChooserCallback?.onReceiveValue(result)

            fileChooserCallback = null
        }
    }

    override fun onBackPressed() {

        if (
            ::webView.isInitialized &&
            webView.canGoBack()
        ) {

            webView.goBack()

        } else {

            super.onBackPressed()
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {

        if (::webView.isInitialized) {
            webView.saveState(outState)
        }

        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {

        if (::webView.isInitialized) {

            webView.stopLoading()

            webView.destroy()
        }
        networkExecutor.shutdown()
        super.onDestroy()
    }

    private fun dp(value: Int): Int {

        return (
            value * resources.displayMetrics.density
        ).toInt()
    }
}
