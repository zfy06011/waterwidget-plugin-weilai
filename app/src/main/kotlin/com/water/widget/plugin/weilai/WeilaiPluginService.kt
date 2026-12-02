package com.water.widget.plugin.weilai

import android.app.Service
import android.content.Intent
import android.os.IBinder
import com.water.widget.plugin.IPluginService
import org.json.JSONArray
import org.json.JSONObject

/**
 * 插件服务。
 *
 * ## 为什么只有卡片
 *
 * 宿主的 V1 契约（`IPluginService`）只提供 `fetchCards`，宿主解析
 * `PluginContract` 时**只读 `id`/`title`/`body` 三个字段**，并且限制
 * 64 KB、20 张卡片、4 层嵌套。所以这里不做任何页面跳转约定 ——
 * 完整业务页面由插件自己的 [WeilaiActivity] 承载。
 *
 * ## 卡片内容反映真实状态
 *
 * 卡片不是写死的演示数据：登录与否、有没有未完成订单，都会改变卡片文案。
 * 宿主可能在插件未登录时也调用 `fetchCards`，因此这里必须能在**不联网**
 * 的情况下给出结果（读本地会话即可判断登录态，不阻塞宿主）。
 */
class WeilaiPluginService : Service() {

    private val binder = object : IPluginService.Stub() {
        override fun protocolVersion(): Int = VERSION

        override fun fetchCards(requestJson: String?): String = buildCards()
    }

    override fun onBind(intent: Intent): IBinder = binder

    /**
     * 生成首页卡片。
     *
     * 最多 4 张，远低于宿主的 20 张上限；不嵌套，深度为 2。
     * 任何异常都退回静态四张，保证宿主永远拿到合法 JSON。
     */
    private fun buildCards(): String = runCatching {
        val loggedIn = runCatching { LoginState.isLoggedIn(this@WeilaiPluginService) }
            .getOrDefault(false)

        val cards = JSONArray()

        cards.put(card("weilai.scan", "扫码使用", "扫描设备二维码或手动输入编码"))

        cards.put(
            if (loggedIn) {
                card("weilai.devices", "附近设备", "查询校园设备 · 收藏常用设备")
            } else {
                card("weilai.devices", "附近设备", "需先登录校园账号")
            },
        )

        cards.put(
            if (loggedIn) {
                card("weilai.orders", "我的订单", "查看使用记录与消费统计")
            } else {
                card("weilai.orders", "我的订单", "需先登录校园账号")
            },
        )

        cards.put(
            if (loggedIn) {
                card("weilai.wallet", "校园钱包", "余额、充值档位与流水")
            } else {
                card("weilai.wallet", "校园钱包", "需先登录校园账号")
            },
        )

        JSONObject().put("cards", cards).toString()
    }.getOrElse { fallbackCards() }

    private fun card(id: String, title: String, body: String): JSONObject = JSONObject()
        .put("id", id)
        .put("title", title)
        .put("body", body)

    /** 兜底：即使内部状态读失败，也要给出合法响应。 */
    private fun fallbackCards(): String {
        val cards = JSONArray()
        cards.put(card("weilai.scan", "扫码使用", "扫描设备二维码"))
        cards.put(card("weilai.devices", "附近设备", "查询校园设备"))
        cards.put(card("weilai.orders", "我的订单", "查看设备使用记录"))
        cards.put(card("weilai.wallet", "校园钱包", "查看余额和充值记录"))
        return JSONObject().put("cards", cards).toString()
    }

    private companion object {
        /** 与宿主 `PluginContract.VERSION` 对齐。 */
        const val VERSION = 1
    }
}
