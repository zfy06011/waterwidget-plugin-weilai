package com.water.widget.plugin.weilai.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import com.water.widget.plugin.weilai.R

/**
 * 宿主向插件传参的 extra key。
 *
 * ## 重要：宿主当前**不发送**这些 extra
 *
 * 这三个 key 是本插件单方面定义的，宿主侧完全没有对应实现：
 * 全仓搜索 `extra.THEME` / `extra.REDUCED_MOTION` / `extra.CARD_ID`
 * 在 `android/` 下零命中；宿主的 `PluginClient` 只 bind 服务并调用
 * `protocolVersion()` 和 `fetchCards()`，**不会启动插件 Activity**，
 * 也没有 `getLaunchIntentForPackage`。
 *
 * 所以现在的实际行为是：
 * - [weilaiUsesDarkTheme] 永远走 `else` 分支，即跟随系统夜间模式；
 * - [HOST_REDUCED_MOTION] 永远取不到，动效只看系统「移除动画」开关；
 * - [HOST_CARD] 永远为 null，`WeilaiTab.forCard(null)` 落到总览页。
 *
 * 保留这套定义是为了等宿主补上启动能力时可以直接对接。
 * **在宿主实现之前，不要声称卡片跳转可用。**
 */
internal const val HOST_THEME = "com.water.widget.plugin.extra.THEME"
internal const val HOST_REDUCED_MOTION = "com.water.widget.plugin.extra.REDUCED_MOTION"
internal const val HOST_CARD = "com.water.widget.plugin.extra.CARD_ID"

/**
 * 应用深浅主题。
 *
 * 必须**在 `super.onCreate()` 之前**调用，否则 `windowBackground`
 * 已经按旧主题解析完成，切换不生效。
 *
 * 注意 `WeilaiTheme` 在 `values/` 与 `values-night/` 下各有一份，
 * 系统夜间模式下会由资源系统自动选中，这里的显式 `setTheme` 只是
 * 为了让宿主显式传 `dark`/`light` 时能覆盖系统设置（宿主暂未传）。
 */
internal fun Activity.applyWeilaiAppearance() {
    setTheme(if (weilaiUsesDarkTheme()) R.style.WeilaiTheme_Dark else R.style.WeilaiTheme_Light)
}

/**
 * 判断是否用深色主题。
 *
 * 优先读宿主传入的 [HOST_THEME]（宿主暂未实现），
 * 取不到时跟随系统夜间模式。
 */
internal fun Context.weilaiUsesDarkTheme(): Boolean = when ((this as? Activity)?.intent?.getStringExtra(HOST_THEME)) {
    "dark" -> true
    "light" -> false
    else -> resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
}

/** 把深浅主题透传给子页面（扫码、收银台），保证三个 Activity 视觉一致。 */
internal fun Intent.withWeilaiAppearance(from: Activity): Intent =
    putExtra(HOST_THEME, from.intent.getStringExtra(HOST_THEME))
