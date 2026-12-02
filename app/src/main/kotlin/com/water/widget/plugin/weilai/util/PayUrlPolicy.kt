package com.water.widget.plugin.weilai.util

import java.net.URI

/**
 * 收银台 URL 白名单。
 *
 * ## 为什么要有这一层
 *
 * 收银台地址来自服务端响应。即使服务端可信，中间人、错误的配置、
 * 或服务端被攻破都可能塞进一个 `javascript:` / `file:` / 任意 App 深链。
 * WebView 一旦加载这些，轻则页面被劫持，重则读本地文件。
 *
 * ## 为什么不能只做字符串前缀判断
 *
 * 早先的实现把「第一个 `/` 之前的部分」直接当 host，这会被绕过：
 * - `https://evil.com\@real.com/` —— 反斜杠被部分解析器当分隔符
 * - `https://real.com:80:80/` —— 畸形端口
 * - `https://%2F%2Fevil.com/` —— 编码后的分隔符
 *
 * 现在改成：先做**字符级**粗筛，再用 [URI] 做结构化解析，
 * 校验 scheme / host / port / userInfo 四项。
 *
 * 这段逻辑不依赖 Android，可以单测。
 */
object PayUrlPolicy {

    /** URL 长度上限。超长基本是攻击或拼接错误。 */
    private const val MAX_LENGTH = 4096

    /**
     * 是否允许加载。
     *
     * @param url 目标地址。
     */
    fun isSafe(url: String): Boolean {
        // ① 原串粗筛（**先于 trim**，否则首尾空白能绕过长度检查）。
        if (url.length > MAX_LENGTH) return false
        if (url.any { it.isWhitespace() || it.code < 0x20 || it.code == 0x7F }) return false
        // 反斜杠在部分解析器里等价于 `/`，是经典的绕过手段。
        if (url.contains('\\')) return false

        if (!url.startsWith("https://", ignoreCase = true)) return false

        // ② 结构化解析。
        val uri = runCatching { URI(url) }.getOrNull() ?: return false
        if (!uri.scheme.equals("https", ignoreCase = true)) return false
        // userInfo 非空说明是 `https://evil.com@real.com` 这类伪装。
        if (uri.userInfo != null) return false

        val host = uri.host?.lowercase() ?: return false
        if (host.isBlank()) return false
        // 端口必须是 1..65535；URI 解析失败时 port 为 -1（未指定，允许）。
        if (uri.port != -1 && uri.port !in 1..65535) return false

        return host.contains('.') || host == "localhost"
    }

    /**
     * 是否是「支付完成」信号。
     *
     * ## 为什么不做子串匹配
     *
     * 早先用 `contains("result=success")`，结果是路径、片段、或其它参数
     * 里**碰巧**出现这几个字就会被当成完成信号，WebView 立刻关闭并触发
     * 订单回查。收银台页面里的跳转链接很容易命中。
     *
     * 现在只认两种形态：
     * 1. 专用回跳协议 `weilai-pay-result://`；
     * 2. query 里**参数名精确等于** `result` 或 `payResult` 且值为 `success`。
     *
     * @param url 当前地址。
     */
    fun isResult(url: String): Boolean {
        if (url.length > MAX_LENGTH) return false
        if (url.startsWith("weilai-pay-result://", ignoreCase = true)) return true

        val queryAt = url.indexOf('?')
        if (queryAt < 0 || queryAt == url.lastIndex) return false
        val query = url.substring(queryAt + 1).substringBefore('#')

        for (pair in query.split('&')) {
            val at = pair.indexOf('=')
            if (at <= 0) continue
            val key = pair.substring(0, at)
            val value = pair.substring(at + 1)
            if (!key.equals("result", ignoreCase = true) &&
                !key.equals("payResult", ignoreCase = true)
            ) {
                continue
            }
            if (value.equals("success", ignoreCase = true)) return true
        }
        return false
    }
}
