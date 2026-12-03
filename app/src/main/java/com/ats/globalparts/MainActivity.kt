package com.ats.globalparts

import android.annotation.SuppressLint
import android.app.Activity
import android.app.DownloadManager
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.net.ConnectivityManager
import android.net.Network
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.MediaStore
import android.view.ContextMenu
import android.view.MenuItem
import android.view.View
import android.view.WindowInsets
import android.webkit.CookieManager
import android.webkit.URLUtil
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.ProgressBar
import android.widget.Toast
import androidx.core.content.FileProvider
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout
import java.io.File

/**
 * 打开 ATS 汽配站的入口页。
 * 第一版用 WebView 直接承载官网，支持：
 * - 下拉刷新与品牌进度条
 * - Cookie 状态持久化（购物车/登录态不丢失）
 * - 原生文件下载器（PDF 手册/规格书/配件清单）
 * - 原生长按菜单（图片保存/分享，链接复制/分享）
 * - 实时网络状态监测与断网自动重连恢复
 * - WhatsApp/邮件/电话 External Intent 跳转
 * - 相机拍照/相册选图通道 (FileProvider)
 * - DeepLink 域名跳转与桌面快捷菜单 (Shortcuts)
 * - 断网兜底卡片与双击退出防误触
 */
class MainActivity : Activity() {

    private lateinit var rootLayout: View
    private lateinit var swipeRefreshLayout: SwipeRefreshLayout
    private lateinit var webView: WebView
    private lateinit var progressBar: ProgressBar

    private lateinit var connectivityManager: ConnectivityManager
    private var networkCallback: ConnectivityManager.NetworkCallback? = null
    private var isOfflineState = false

    private var filePathCallback: ValueCallback<Array<Uri>>? = null
    private var cameraImageUri: Uri? = null
    private var backPressedTime: Long = 0

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        rootLayout = findViewById(R.id.rootLayout)
        swipeRefreshLayout = findViewById(R.id.swipeRefreshLayout)
        webView = findViewById(R.id.webView)
        progressBar = findViewById(R.id.progressBar)

        setupInsets()
        setupSwipeRefresh()
        setupWebView()
        setupNetworkCallback()

        val initialUrl = intent?.dataString ?: HOME_URL
        webView.loadUrl(initialUrl)
    }

    override fun onNewIntent(intent: Intent?) {
        super.onNewIntent(intent)
        setIntent(intent)
        val targetUrl = intent?.dataString
        if (!targetUrl.isNullOrEmpty()) {
            webView.loadUrl(targetUrl)
        }
    }

    private fun setupInsets() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            rootLayout.setOnApplyWindowInsetsListener { v, insets ->
                val sysInsets = insets.getInsets(WindowInsets.Type.systemBars())
                v.setPadding(sysInsets.left, sysInsets.top, sysInsets.right, sysInsets.bottom)
                insets
            }
        } else {
            @Suppress("DEPRECATION")
            rootLayout.setOnApplyWindowInsetsListener { v, insets ->
                v.setPadding(
                    insets.systemWindowInsetLeft,
                    insets.systemWindowInsetTop,
                    insets.systemWindowInsetRight,
                    insets.systemWindowInsetBottom
                )
                insets
            }
        }
    }

    private fun setupSwipeRefresh() {
        swipeRefreshLayout.setColorSchemeColors(Color.parseColor("#0284C7"), Color.parseColor("#1C4482"))
        swipeRefreshLayout.setOnChildScrollUpCallback { _, _ ->
            webView.scrollY > 0
        }
        swipeRefreshLayout.setOnRefreshListener {
            webView.reload()
        }
    }

    private fun setupNetworkCallback() {
        connectivityManager = getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
        networkCallback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                runOnUiThread {
                    if (isOfflineState) {
                        isOfflineState = false
                        Toast.makeText(this@MainActivity, "网络已重连，正在恢复页面...", Toast.LENGTH_SHORT).show()
                        webView.reload()
                    }
                }
            }

            override fun onLost(network: Network) {
                runOnUiThread {
                    Toast.makeText(this@MainActivity, "网络连接已断开", Toast.LENGTH_SHORT).show()
                }
            }
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            connectivityManager.registerDefaultNetworkCallback(networkCallback!!)
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun setupWebView() {
        webView.setLayerType(View.LAYER_TYPE_HARDWARE, null)
        registerForContextMenu(webView) // 注册长按菜单

        val cookieManager = CookieManager.getInstance()
        cookieManager.setAcceptCookie(true)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            cookieManager.setAcceptThirdPartyCookies(webView, true)
        }

        webView.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            allowFileAccess = true
            useWideViewPort = true
            loadWithOverviewMode = true
            cacheMode = WebSettings.LOAD_DEFAULT

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                mixedContentMode = WebSettings.MIXED_CONTENT_COMPATIBILITY_MODE
            }

            val defaultUserAgent = userAgentString
            userAgentString = "$defaultUserAgent ATSApp/1.0"
        }

        webView.setDownloadListener { url, userAgent, contentDisposition, mimetype, _ ->
            downloadFile(url, userAgent, contentDisposition, mimetype)
        }

        webView.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(
                view: WebView?,
                request: WebResourceRequest?
            ): Boolean {
                val url = request?.url?.toString() ?: return false
                return handleExternalUrl(url)
            }

            @Suppress("DEPRECATION", "OVERRIDE_DEPRECATION")
            @Deprecated("Deprecated in Java")
            override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                return handleExternalUrl(url ?: "")
            }

            override fun onPageFinished(view: WebView?, url: String?) {
                super.onPageFinished(view, url)
                swipeRefreshLayout.isRefreshing = false
                progressBar.visibility = View.GONE
                CookieManager.getInstance().flush()
            }

            override fun onReceivedError(
                view: WebView?,
                request: WebResourceRequest?,
                error: WebResourceError?
            ) {
                super.onReceivedError(view, request, error)
                swipeRefreshLayout.isRefreshing = false
                progressBar.visibility = View.GONE

                if (request?.isForMainFrame == true) {
                    isOfflineState = true
                    val errorHtml = """
                        <!DOCTYPE html>
                        <html>
                        <head>
                            <meta charset="utf-8">
                            <meta name="viewport" content="width=device-width, initial-scale=1.0">
                            <style>
                                body { font-family: system-ui, -apple-system, sans-serif; text-align: center; padding: 40px 20px; background: #f8fafc; color: #1e293b; margin: 0; display: flex; align-items: center; justify-content: center; min-height: 100vh; box-sizing: border-box; }
                                .card { background: white; padding: 32px 24px; border-radius: 16px; box-shadow: 0 10px 25px -5px rgba(0,0,0,0.05); max-width: 320px; width: 100%; }
                                .icon { font-size: 48px; margin-bottom: 16px; }
                                h2 { color: #0f172a; margin: 0 0 8px 0; font-size: 20px; font-weight: 700; }
                                p { color: #64748b; font-size: 14px; margin: 0 0 24px 0; line-height: 1.5; }
                                button { background: #0284c7; color: white; border: none; padding: 12px 28px; border-radius: 10px; font-size: 15px; font-weight: 600; cursor: pointer; width: 100%; transition: background 0.2s; }
                                button:active { background: #0369a1; }
                            </style>
                        </head>
                        <body>
                            <div class="card">
                                <div class="icon">📡</div>
                                <h2>网络连接受阻</h2>
                                <p>无法连接到 ATS 汽配服务，请检查手机网络后重试。</p>
                                <button onclick="location.href='$HOME_URL'">重新加载</button>
                            </div>
                        </body>
                        </html>
                    """.trimIndent()
                    view?.loadDataWithBaseURL(null, errorHtml, "text/html", "UTF-8", null)
                }
            }
        }

        webView.webChromeClient = object : WebChromeClient() {
            override fun onProgressChanged(view: WebView?, newProgress: Int) {
                if (newProgress < 100) {
                    progressBar.visibility = View.VISIBLE
                    progressBar.progress = newProgress
                } else {
                    progressBar.visibility = View.GONE
                }
                super.onProgressChanged(view, newProgress)
            }

            override fun onShowFileChooser(
                webView: WebView?,
                filePathCallback: ValueCallback<Array<Uri>>?,
                fileChooserParams: FileChooserParams?
            ): Boolean {
                this@MainActivity.filePathCallback?.onReceiveValue(null)
                this@MainActivity.filePathCallback = filePathCallback

                var takePictureIntent: Intent? = Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                if (takePictureIntent?.resolveActivity(packageManager) != null) {
                    val photoFile: File? = try {
                        File.createTempFile("ATS_PART_", ".jpg", cacheDir)
                    } catch (e: Exception) {
                        null
                    }
                    if (photoFile != null) {
                        cameraImageUri = FileProvider.getUriForFile(
                            this@MainActivity,
                            "$packageName.fileprovider",
                            photoFile
                        )
                        takePictureIntent.putExtra(MediaStore.EXTRA_OUTPUT, cameraImageUri)
                    } else {
                        takePictureIntent = null
                    }
                } else {
                    takePictureIntent = null
                }

                val contentSelectionIntent = Intent(Intent.ACTION_GET_CONTENT).apply {
                    addCategory(Intent.CATEGORY_OPENABLE)
                    type = "image/*"
                }

                val intentArray: Array<Intent> = takePictureIntent?.let { arrayOf(it) } ?: emptyArray()

                val chooserIntent = Intent(Intent.ACTION_CHOOSER).apply {
                    putExtra(Intent.EXTRA_INTENT, contentSelectionIntent)
                    putExtra(Intent.EXTRA_TITLE, "选择照片或拍摄零件")
                    putExtra(Intent.EXTRA_INITIAL_INTENTS, intentArray)
                }

                return try {
                    @Suppress("DEPRECATION")
                    startActivityForResult(chooserIntent, FILE_CHOOSER_REQUEST_CODE)
                    true
                } catch (e: Exception) {
                    this@MainActivity.filePathCallback?.onReceiveValue(null)
                    this@MainActivity.filePathCallback = null
                    false
                }
            }
        }
    }

    private fun handleExternalUrl(url: String): Boolean {
        if (url.startsWith("whatsapp://") || url.contains("wa.me") || url.startsWith("mailto:") || url.startsWith("tel:")) {
            return try {
                val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                startActivity(intent)
                true
            } catch (e: ActivityNotFoundException) {
                if (url.startsWith("whatsapp://") || url.contains("wa.me")) {
                    Toast.makeText(this, "未检测到 WhatsApp 应用", Toast.LENGTH_SHORT).show()
                } else if (url.startsWith("mailto:")) {
                    Toast.makeText(this, "未检测到邮件应用", Toast.LENGTH_SHORT).show()
                } else if (url.startsWith("tel:")) {
                    Toast.makeText(this, "未检测到电话应用", Toast.LENGTH_SHORT).show()
                }
                true
            }
        }
        return false
    }

    override fun onCreateContextMenu(menu: ContextMenu?, v: View?, menuInfo: ContextMenu.ContextMenuInfo?) {
        super.onCreateContextMenu(menu, v, menuInfo)
        val hitTestResult = webView.hitTestResult
        when (hitTestResult.type) {
            WebView.HitTestResult.IMAGE_TYPE,
            WebView.HitTestResult.SRC_IMAGE_ANCHOR_TYPE -> {
                menu?.setHeaderTitle("图片操作")
                menu?.add(0, MENU_ID_SAVE_IMAGE, 0, "保存图片到手机")
                menu?.add(0, MENU_ID_SHARE_LINK, 0, "分享图片链接")
            }
            WebView.HitTestResult.SRC_ANCHOR_TYPE -> {
                menu?.setHeaderTitle("网页链接操作")
                menu?.add(0, MENU_ID_COPY_LINK, 0, "复制链接")
                menu?.add(0, MENU_ID_SHARE_LINK, 0, "分享链接")
            }
        }
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val hitTestResult = webView.hitTestResult
        val extraUrl = hitTestResult.extra ?: return super.onContextItemSelected(item)

        when (item.itemId) {
            MENU_ID_SAVE_IMAGE -> {
                val mimeType = "image/jpeg" // fallback
                downloadFile(extraUrl, webView.settings.userAgentString, null, mimeType)
                return true
            }
            MENU_ID_COPY_LINK -> {
                val clipboard = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                val clip = ClipData.newPlainText("ATS Parts Link", extraUrl)
                clipboard.setPrimaryClip(clip)
                Toast.makeText(this, "链接已复制", Toast.LENGTH_SHORT).show()
                return true
            }
            MENU_ID_SHARE_LINK -> {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, extraUrl)
                }
                startActivity(Intent.createChooser(shareIntent, "分享链接至"))
                return true
            }
        }
        return super.onContextItemSelected(item)
    }

    private fun downloadFile(url: String, userAgent: String?, contentDisposition: String?, mimetype: String?) {
        try {
            val request = DownloadManager.Request(Uri.parse(url)).apply {
                setMimeType(mimetype)
                addRequestHeader("User-Agent", userAgent)
                val cookie = CookieManager.getInstance().getCookie(url)
                if (!cookie.isNullOrEmpty()) {
                    addRequestHeader("Cookie", cookie)
                }
                val fileName = URLUtil.guessFileName(url, contentDisposition, mimetype)
                setTitle(fileName)
                setDescription("正在保存...")
                setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val downloadManager = getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadManager.enqueue(request)
            Toast.makeText(this, "开始下载...", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(this, "下载失败，请重试", Toast.LENGTH_SHORT).show()
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        @Suppress("DEPRECATION")
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == FILE_CHOOSER_REQUEST_CODE) {
            val results: Array<Uri>? = if (resultCode == RESULT_OK) {
                if (data == null || data.data == null) {
                    cameraImageUri?.let { arrayOf(it) }
                } else {
                    val dataString = data.dataString
                    if (dataString != null) {
                        arrayOf(Uri.parse(dataString))
                    } else {
                        null
                    }
                }
            } else {
                null
            }
            filePathCallback?.onReceiveValue(results)
            filePathCallback = null
            cameraImageUri = null
        }
    }

    @Deprecated("Deprecated in API 33")
    override fun onBackPressed() {
        if (webView.canGoBack()) {
            webView.goBack()
        } else {
            if (System.currentTimeMillis() - backPressedTime > 2000) {
                Toast.makeText(this, "再按一次退出 ATS 汽配", Toast.LENGTH_SHORT).show()
                backPressedTime = System.currentTimeMillis()
            } else {
                @Suppress("DEPRECATION")
                super.onBackPressed()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        CookieManager.getInstance().flush()
    }

    override fun onDestroy() {
        networkCallback?.let {
            try {
                connectivityManager.unregisterNetworkCallback(it)
            } catch (e: Exception) {
                // ignore
            }
        }
        webView.stopLoading()
        webView.destroy()
        super.onDestroy()
    }

    private companion object {
        const val HOME_URL = "https://atsglobalparts.com"
        const val FILE_CHOOSER_REQUEST_CODE = 1001
        const val MENU_ID_SAVE_IMAGE = 1
        const val MENU_ID_COPY_LINK = 2
        const val MENU_ID_SHARE_LINK = 3
    }
}