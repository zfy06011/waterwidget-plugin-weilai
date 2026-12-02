package com.water.widget.plugin.weilai

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.os.Bundle
import android.view.ViewGroup
import android.webkit.WebResourceRequest
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.LinearLayout
import android.widget.TextView
import com.water.widget.plugin.weilai.ui.WeilaiPalette
import com.water.widget.plugin.weilai.ui.applyWeilaiAppearance

/**
 * H5 收银台（`payByAbc` / `lakalaPay-*` 的落地页）。
 *
 * ## 只允许 https
 *
 * 收银台地址来自服务端，但**服务端也可能被中间人篡改**。这里做三道限制：
 * 1. 只允许 `https://`，`http://` 直接拒绝（收银台没有理由走明文）；
 * 2. 拒绝 `javascript:` / `file:` / `content:` 等本地协议；
 * 3. 站内跳转仍只放行 https，其它 scheme 一律不外跳 —— 支付页里的
 *    「打开 App」类深链不该由插件代劳。
 *
 * ## 不做 JS 桥
 *
 * 不加 `addJavascriptInterface`。收银台不需要原生能力，加了等于给
 * 页面里的任意 JS 开一个通往插件的洞。
 *
 * ## 结果回传
 *
 * 页面跳转到 `weilai-pay-result://` 或 URL 里出现 `success` / `result=success`
 * 时视为用户已完成支付，回传 `RESULT_OK`。**但这只是「用户走完了页面」，
 * 真正的到账以服务端 `getByOrderNo` 轮询为准**，调用方必须再查一次。
 */
class PayWebActivity : android.app.Activity() {

    private lateinit var webView: WebView
    private lateinit var titleView: TextView
    private lateinit var palette: WeilaiPalette
    private var finished = false

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        applyWeilaiAppearance()
        super.onCreate(savedInstanceState)
        palette = WeilaiPalette(this)
        val url = intent.getStringExtra(EXTRA_URL).orEmpty()
        if (!isSafeUrl(url)) {
            finish()
            return
        }

        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(palette.surface)
        }

        titleView = TextView(this).apply {
            text = "收银台"
            textSize = 16f
            setTextColor(palette.ink)
            setPadding(dp(16), dp(14), dp(16), dp(10))
        }
        root.addView(titleView)

        webView = WebView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                0,
                1f,
            )
            settings.apply {
                javaScriptEnabled = true
                domStorageEnabled = true
                // 收银台不需要定位/文件，关掉减少攻击面。
                setGeolocationEnabled(false)
                allowFileAccess = false
                allowContentAccess = false
                mixedContentMode = WebSettings.MIXED_CONTENT_NEVER_ALLOW
                // 统一 UA 尾巴便于服务端识别；不改主 UA 以免被风控。
                userAgentString = userAgentString + " WaterWidgetWeilai/1.0"
            }
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(
                    view: WebView,
                    request: WebResourceRequest,
                ): Boolean {
                    val target = request.url.toString()
                    if (isResultUrl(target)) {
                        completeAndFinish()
                        return true
                    }
                    if (!isSafeUrl(target)) {
                        // 非 https（含各类 App 深链）一律不外跳、不在页内打开。
                        return true
                    }
                    return false
                }

                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                    super.onPageStarted(view, url, favicon)
                    if (url != null && isResultUrl(url)) completeAndFinish()
                }
            }
            loadUrl(url)
        }
        root.addView(webView)

        root.addView(TextView(this).apply {
            text = "我已完成支付"
            textSize = 12f
            gravity = android.view.Gravity.CENTER
            setTextColor(palette.onAction)
            background = palette.roundedFill(palette.actionFill, 11)
            setPadding(dp(16), dp(14), dp(16), dp(14))
            setOnClickListener { completeAndFinish() }
        })

        setContentView(root)
    }

    /**
     * 是否允许加载。逻辑在 [com.water.widget.plugin.weilai.util.PayUrlPolicy]，可单测。
     *
     * @param url 目标地址。
     */
    internal fun isSafeUrl(url: String): Boolean =
        com.water.widget.plugin.weilai.util.PayUrlPolicy.isSafe(url)

    /**
     * 是否是支付完成信号。
     *
     * @param url 当前地址。
     */
    internal fun isResultUrl(url: String): Boolean =
        com.water.widget.plugin.weilai.util.PayUrlPolicy.isResult(url)

    private fun completeAndFinish() {
        if (finished) return
        finished = true
        setResult(RESULT_OK)
        finish()
    }

    override fun onDestroy() {
        runCatching {
            webView.stopLoading()
            webView.destroy()
        }
        super.onDestroy()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    companion object {
        /** 收银台地址。 */
        const val EXTRA_URL = "pay_url"

        /**
         * 构造启动 Intent。
         * @param url 收银台地址。
         */
        fun intent(activity: android.app.Activity, url: String): Intent =
            Intent(activity, PayWebActivity::class.java).putExtra(EXTRA_URL, url)
    }
}
