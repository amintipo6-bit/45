package com.example.container

import android.annotation.SuppressLint
import android.app.ActivityManager
import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.net.http.SslError
import android.os.Build
import android.os.Bundle
import android.webkit.CookieManager
import android.webkit.SslErrorHandler
import android.webkit.ValueCallback
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Backspace
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.DesktopWindows
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PhoneAndroid
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WifiOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.engine.PinSecurity
import com.example.engine.SlotRegistry
import com.example.ui.theme.XCloneProTheme
import java.io.File

/**
 * Isolated multi-process Web Sandbox container.
 * Each subclass runs inside its own Android OS process (:clone_slot_1 .. :clone_slot_8)
 * with its own WebView.setDataDirectorySuffix() so cookies, LocalStorage, IndexedDB,
 * and Recents task cards stay strictly separated.
 */
abstract class CloneContainerActivity : ComponentActivity() {

    private var webViewRef: WebView? = null
    private var filePathCallback: ValueCallback<Array<Uri>>? = null

    private var cloneId by mutableStateOf("")
    private var displayName by mutableStateOf("Clone")
    private var targetUrl by mutableStateOf("https://example.com")
    private var slotNumber by mutableIntStateOf(1)
    private var accentColorHex by mutableStateOf(0xFF00B8D4L)
    private var badgeSymbol by mutableStateOf("1")
    private var requiredPinHash by mutableStateOf<String?>(null)
    private var isArabic by mutableStateOf(true)
    private var desktopMode by mutableStateOf(false)
    private var isUnlocked by mutableStateOf(true)
    private var loadProgress by mutableIntStateOf(0)
    private var pageError by mutableStateOf<String?>(null)
    private var sslWarningUrl by mutableStateOf<String?>(null)
    private var pendingSslHandler: SslErrorHandler? = null
    private var confirmWipeOpen by mutableStateOf(false)
    private var currentUrl by mutableStateOf("")

    private val fileChooserLauncher = registerForActivityResult(
        ActivityResultContracts.OpenMultipleDocuments(),
    ) { uris ->
        filePathCallback?.onReceiveValue(uris.toTypedArray())
        filePathCallback = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        readLaunchExtras(intent)
        applyTaskDescription()
        persistSlotHeartbeat()

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    val wv = webViewRef
                    if (isUnlocked && wv != null && wv.canGoBack()) {
                        wv.goBack()
                    } else {
                        moveTaskToBack(false)
                        finish()
                    }
                }
            },
        )

        setContent {
            val layoutDir = if (isArabic) LayoutDirection.Rtl else LayoutDirection.Ltr
            XCloneProTheme(darkTheme = true) {
                CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
                    if (!isUnlocked && !requiredPinHash.isNullOrBlank()) {
                        ClonePinGate(
                            displayName = displayName,
                            accentColor = Color(accentColorHex),
                            isArabic = isArabic,
                            expectedHash = requiredPinHash!!,
                            onUnlocked = { isUnlocked = true },
                            onCancel = { finish() },
                        )
                    } else {
                        ContainerWorkspace(
                            displayName = displayName,
                            slotNumber = slotNumber,
                            badgeSymbol = badgeSymbol,
                            accentColor = Color(accentColorHex),
                            isArabic = isArabic,
                            progress = loadProgress,
                            desktopMode = desktopMode,
                            pageError = pageError,
                            currentUrl = currentUrl.ifBlank { targetUrl },
                            onBack = {
                                val wv = webViewRef
                                if (wv != null && wv.canGoBack()) wv.goBack() else finish()
                            },
                            onClose = { finish() },
                            onHome = {
                                pageError = null
                                webViewRef?.loadUrl(targetUrl)
                            },
                            onReload = {
                                pageError = null
                                webViewRef?.reload()
                            },
                            onToggleDesktop = {
                                desktopMode = !desktopMode
                                webViewRef?.let { wv ->
                                    wv.settings.userAgentString = resolveUserAgent(desktopMode)
                                    wv.settings.useWideViewPort = desktopMode
                                    wv.settings.loadWithOverviewMode = desktopMode
                                    wv.reload()
                                }
                            },
                            onRequestWipe = { confirmWipeOpen = true },
                            onRetryError = {
                                pageError = null
                                webViewRef?.loadUrl(currentUrl.ifBlank { targetUrl })
                            },
                            webViewFactory = { ctx ->
                                createIsolatedWebView(ctx).also { webViewRef = it }
                            },
                        )
                    }

                    if (sslWarningUrl != null) {
                        AlertDialog(
                            onDismissRequest = {
                                pendingSslHandler?.cancel()
                                pendingSslHandler = null
                                sslWarningUrl = null
                            },
                            icon = { Icon(Icons.Filled.Shield, contentDescription = null, tint = MaterialTheme.colorScheme.error) },
                            title = { Text(if (isArabic) "تحذير شهادة أمان SSL" else "SSL Security Warning") },
                            text = {
                                Text(
                                    if (isArabic) {
                                        "تعذر التحقق من شهادة الأمان للموقع:\n$sslWarningUrl\nتم إيقاف التحميل لحماية بيانات حسابك."
                                    } else {
                                        "Certificate verification failed for:\n$sslWarningUrl\nLoading was blocked to protect your session."
                                    },
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    pendingSslHandler?.cancel()
                                    pendingSslHandler = null
                                    sslWarningUrl = null
                                }) {
                                    Text(if (isArabic) "إغلاق بأمان" else "Close Safely")
                                }
                            },
                        )
                    }

                    if (confirmWipeOpen) {
                        AlertDialog(
                            onDismissRequest = { confirmWipeOpen = false },
                            title = { Text(if (isArabic) "مسح جلسة هذه المساحة؟" else "Clear This Slot's Session?") },
                            text = {
                                Text(
                                    if (isArabic) {
                                        "سيتم تسجيل الخروج وحذف ملفات الارتباط والذاكرة المؤقتة لهذه النسخة فقط دون التأثير على أي نسخة أخرى."
                                    } else {
                                        "Signs out and clears cookies & cache for this clone only. Other clones remain untouched."
                                    },
                                )
                            },
                            confirmButton = {
                                TextButton(onClick = {
                                    confirmWipeOpen = false
                                    wipeCurrentSlotSession()
                                }) {
                                    Text(if (isArabic) "مسح" else "Clear", color = MaterialTheme.colorScheme.error)
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { confirmWipeOpen = false }) {
                                    Text(if (isArabic) "إلغاء" else "Cancel")
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        val oldUrl = targetUrl
        readLaunchExtras(intent)
        applyTaskDescription()
        if (targetUrl != oldUrl && isUnlocked) {
            webViewRef?.loadUrl(targetUrl)
        }
    }

    private fun readLaunchExtras(intent: Intent) {
        cloneId = intent.getStringExtra(EXTRA_CLONE_ID).orEmpty().ifBlank { "slot_$slotNumber" }
        displayName = intent.getStringExtra(EXTRA_DISPLAY_NAME).orEmpty().ifBlank { "X Clone" }
        targetUrl = intent.getStringExtra(EXTRA_TARGET_URL).orEmpty().ifBlank { "https://example.com" }
        slotNumber = intent.getIntExtra(EXTRA_SLOT_NUMBER, defaultSlotNumber())
        accentColorHex = intent.getLongExtra(EXTRA_ACCENT_COLOR, 0xFF00B8D4L)
        badgeSymbol = intent.getStringExtra(EXTRA_BADGE_SYMBOL).orEmpty().ifBlank { "$slotNumber" }
        requiredPinHash = intent.getStringExtra(EXTRA_PIN_HASH)?.takeIf { it.isNotBlank() }
        desktopMode = intent.getBooleanExtra(EXTRA_DESKTOP_UA, false)
        isArabic = intent.getBooleanExtra(EXTRA_IS_ARABIC, true)
        isUnlocked = requiredPinHash == null
        currentUrl = targetUrl
    }

    private fun applyTaskDescription() {
        val label = "$displayName (#$slotNumber)"
        val colorInt = accentColorHex.toInt()
        val taskDesc = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            ActivityManager.TaskDescription(label, 0, colorInt)
        } else {
            @Suppress("DEPRECATION")
            ActivityManager.TaskDescription(label, null, colorInt)
        }
        runCatching { setTaskDescription(taskDesc) }
    }

    private fun persistSlotHeartbeat() {
        runCatching {
            val dir = SlotRegistry.cloneMetadataDir(this, cloneId)
            dir.mkdirs()
            File(dir, "runtime.meta").writeText(
                "slot=$slotNumber\nprocess=${SlotRegistry.processSuffixForSlot(slotNumber)}\nurl=$targetUrl\nupdated=${System.currentTimeMillis()}\n",
            )
        }
    }

    @SuppressLint("SetJavaScriptEnabled")
    private fun createIsolatedWebView(context: android.content.Context): WebView {
        return WebView(context).apply {
            val cookieManager = CookieManager.getInstance()
            cookieManager.setAcceptCookie(true)
            cookieManager.setAcceptThirdPartyCookies(this, true)

            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                databaseEnabled = true
                loadsImagesAutomatically = true
                javaScriptCanOpenWindowsAutomatically = false
                setSupportMultipleWindows(false)
                allowFileAccess = false
                allowContentAccess = true
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                cacheMode = WebSettings.LOAD_DEFAULT
                builtInZoomControls = true
                displayZoomControls = false
                useWideViewPort = desktopMode
                loadWithOverviewMode = desktopMode
                userAgentString = resolveUserAgent(desktopMode)
                mediaPlaybackRequiresUserGesture = true
            }

            webViewClient = object : WebViewClient() {
                override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    url?.let { currentUrl = it }
                    pageError = null
                }

                override fun onPageFinished(view: WebView?, url: String?) {
                    super.onPageFinished(view, url)
                    url?.let { currentUrl = it }
                    CookieManager.getInstance().flush()
                }

                override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                    val uri = request?.url ?: return false
                    return when (uri.scheme?.lowercase()) {
                        "https", "http" -> false
                        "mailto", "tel" -> {
                            runCatching { startActivity(Intent(Intent.ACTION_VIEW, uri)) }
                            true
                        }
                        else -> true // Keep strict sandbox containment
                    }
                }

                override fun onReceivedError(
                    view: WebView?,
                    request: WebResourceRequest?,
                    error: WebResourceError?,
                ) {
                    super.onReceivedError(view, request, error)
                    if (request?.isForMainFrame == true) {
                        pageError = error?.description?.toString()
                            ?: if (isArabic) "تعذر تحميل الصفحة" else "Unable to load page"
                    }
                }

                override fun onReceivedSslError(
                    view: WebView?,
                    handler: SslErrorHandler?,
                    error: SslError?,
                ) {
                    pendingSslHandler = handler
                    sslWarningUrl = error?.url ?: currentUrl
                }
            }

            webChromeClient = object : WebChromeClient() {
                override fun onProgressChanged(view: WebView?, newProgress: Int) {
                    loadProgress = newProgress
                }

                override fun onShowFileChooser(
                    webView: WebView?,
                    callback: ValueCallback<Array<Uri>>?,
                    fileChooserParams: FileChooserParams?,
                ): Boolean {
                    filePathCallback?.onReceiveValue(null)
                    filePathCallback = callback
                    val mimeTypes = fileChooserParams?.acceptTypes
                        ?.filter { it.isNotBlank() }
                        ?.toTypedArray()
                        ?.takeIf { it.isNotEmpty() }
                        ?: arrayOf("*/*")
                    return runCatching {
                        fileChooserLauncher.launch(mimeTypes)
                        true
                    }.getOrElse {
                        filePathCallback = null
                        false
                    }
                }
            }

            loadUrl(targetUrl)
        }
    }

    private fun resolveUserAgent(desktop: Boolean): String {
        return if (desktop) {
            "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Safari/537.36"
        } else {
            "Mozilla/5.0 (Linux; Android ${Build.VERSION.RELEASE}; ${Build.MODEL}) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/131.0.0.0 Mobile Safari/537.36"
        }
    }

    private fun wipeCurrentSlotSession() {
        runCatching {
            CookieManager.getInstance().removeAllCookies(null)
            CookieManager.getInstance().flush()
            webViewRef?.clearCache(true)
            webViewRef?.clearHistory()
            webViewRef?.clearFormData()
            webViewRef?.loadUrl(targetUrl)
            Toast.makeText(
                this,
                if (isArabic) "تم مسح جلسة هذه المساحة فقط" else "Cleared session for this clone only",
                Toast.LENGTH_SHORT,
            ).show()
        }
    }

    override fun onPause() {
        super.onPause()
        runCatching {
            CookieManager.getInstance().flush()
            webViewRef?.onPause()
        }
    }

    override fun onResume() {
        super.onResume()
        runCatching { webViewRef?.onResume() }
    }

    override fun onDestroy() {
        pendingSslHandler?.cancel()
        pendingSslHandler = null
        filePathCallback?.onReceiveValue(null)
        filePathCallback = null
        webViewRef?.let { wv ->
            runCatching {
                wv.stopLoading()
                wv.destroy()
            }
        }
        webViewRef = null
        super.onDestroy()
    }

    abstract fun defaultSlotNumber(): Int

    companion object {
        const val EXTRA_CLONE_ID = "extra_clone_id"
        const val EXTRA_DISPLAY_NAME = "extra_display_name"
        const val EXTRA_TARGET_URL = "extra_target_url"
        const val EXTRA_SLOT_NUMBER = "extra_slot_number"
        const val EXTRA_ACCENT_COLOR = "extra_accent_color"
        const val EXTRA_BADGE_SYMBOL = "extra_badge_symbol"
        const val EXTRA_PIN_HASH = "extra_pin_hash"
        const val EXTRA_DESKTOP_UA = "extra_desktop_ua"
        const val EXTRA_IS_ARABIC = "extra_is_arabic"
    }
}

@Composable
private fun ContainerWorkspace(
    displayName: String,
    slotNumber: Int,
    badgeSymbol: String,
    accentColor: Color,
    isArabic: Boolean,
    progress: Int,
    desktopMode: Boolean,
    pageError: String?,
    currentUrl: String,
    onBack: () -> Unit,
    onClose: () -> Unit,
    onHome: () -> Unit,
    onReload: () -> Unit,
    onToggleDesktop: () -> Unit,
    onRequestWipe: () -> Unit,
    onRetryError: () -> Unit,
    webViewFactory: (android.content.Context) -> WebView,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        // Minimalist isolated-process header bar
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("container_back_btn")) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = if (isArabic) "رجوع" else "Back",
                        modifier = Modifier.size(20.dp),
                    )
                }

                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(accentColor.copy(alpha = 0.2f))
                        .border(1.dp, accentColor, RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = badgeSymbol.take(2),
                        color = accentColor,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = if (isArabic) "عملية معزولة #$slotNumber" else "Isolated Slot #$slotNumber",
                        style = MaterialTheme.typography.labelSmall,
                        color = accentColor,
                        maxLines = 1,
                    )
                }

                IconButton(onClick = onToggleDesktop, modifier = Modifier.testTag("container_ua_btn")) {
                    Icon(
                        imageVector = if (desktopMode) Icons.Filled.DesktopWindows else Icons.Filled.PhoneAndroid,
                        contentDescription = if (isArabic) "وضع سطح المكتب" else "Desktop Mode",
                        tint = if (desktopMode) accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onHome, modifier = Modifier.testTag("container_home_btn")) {
                    Icon(Icons.Filled.Home, contentDescription = "Home", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onReload, modifier = Modifier.testTag("container_reload_btn")) {
                    Icon(Icons.Filled.Refresh, contentDescription = "Reload", modifier = Modifier.size(18.dp))
                }
                IconButton(onClick = onRequestWipe, modifier = Modifier.testTag("container_wipe_btn")) {
                    Icon(
                        Icons.Filled.DeleteSweep,
                        contentDescription = if (isArabic) "مسح الجلسة" else "Clear Session",
                        modifier = Modifier.size(18.dp),
                    )
                }
                IconButton(onClick = onClose, modifier = Modifier.testTag("container_close_btn")) {
                    Icon(Icons.Filled.Close, contentDescription = "Close", modifier = Modifier.size(18.dp))
                }
            }
        }

        if (progress in 1..99) {
            LinearProgressIndicator(
                progress = { progress / 100f },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(2.dp),
                color = accentColor,
            )
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            AndroidView(
                factory = webViewFactory,
                modifier = Modifier.fillMaxSize(),
            )

            if (pageError != null) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Filled.WifiOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(56.dp),
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = if (isArabic) "تعذر الاتصال داخل المساحة المعزولة" else "Connection Error Inside Sandbox",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "$pageError\n$currentUrl",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(20.dp))
                        Button(onClick = onRetryError) {
                            Text(if (isArabic) "إعادة المحاولة" else "Retry")
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ClonePinGate(
    displayName: String,
    accentColor: Color,
    isArabic: Boolean,
    expectedHash: String,
    onUnlocked: () -> Unit,
    onCancel: () -> Unit,
) {
    var entered by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf(false) }

    Surface(
        modifier = Modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing),
        color = MaterialTheme.colorScheme.background,
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(accentColor.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(30.dp),
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = displayName,
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isArabic) "أدخل رمز القفل (4 أرقام)" else "Enter 4-digit Clone PIN",
                style = MaterialTheme.typography.bodyMedium,
                color = if (errorMsg) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(24.dp))

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                repeat(4) { idx ->
                    val filled = idx < entered.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(if (filled) accentColor else MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                }
            }

            Spacer(modifier = Modifier.height(28.dp))

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("", "0", "DEL"),
            )
            rows.forEach { row ->
                Row(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    modifier = Modifier.padding(vertical = 6.dp),
                ) {
                    row.forEach { key ->
                        when (key) {
                            "" -> Spacer(modifier = Modifier.size(68.dp))
                            "DEL" -> OutlinedButton(
                                onClick = {
                                    if (entered.isNotEmpty()) {
                                        entered = entered.dropLast(1)
                                        errorMsg = false
                                    }
                                },
                                modifier = Modifier.size(68.dp),
                                shape = CircleShape,
                            ) {
                                Icon(Icons.Filled.Backspace, contentDescription = "Delete", modifier = Modifier.size(20.dp))
                            }
                            else -> Button(
                                onClick = {
                                    if (entered.length < 4) {
                                        entered += key
                                        errorMsg = false
                                        if (entered.length == 4) {
                                            if (PinSecurity.verifyPin(entered, expectedHash)) {
                                                onUnlocked()
                                            } else {
                                                errorMsg = true
                                                entered = ""
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.size(68.dp),
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    contentColor = MaterialTheme.colorScheme.onSurface,
                                ),
                            ) {
                                Text(key, fontSize = 20.sp, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
            TextButton(onClick = onCancel) {
                Text(if (isArabic) "إلغاء" else "Cancel")
            }
        }
    }
}
