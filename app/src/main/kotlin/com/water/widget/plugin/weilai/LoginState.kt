package com.water.widget.plugin.weilai

import android.content.Context
import com.water.widget.plugin.weilai.auth.LoginRepository
import com.water.widget.plugin.weilai.auth.SessionStore

/**
 * 插件内共享的登录状态查询。
 *
 * 单独抽出来是因为 [WeilaiPluginService] 运行在宿主的 binder 调用里，
 * 它需要**不建网络、不建仓库**就能判断登录态 —— 宿主的卡片请求不该
 * 因为插件在建对象而变慢。
 */
object LoginState {

    /**
     * 当前是否已登录。
     *
     * 只读本地加密会话，不发网络请求。跳过了 token 是否过期的判断 ——
     * 过期由实际接口返回 `101001` 时处理，不在这里猜。
     *
     * @param context 任意上下文。
     */
    fun isLoggedIn(context: Context): Boolean =
        SessionStore(context).hasSession()

    /** 取登录仓库（会读 Keystore）。 */
    fun repository(context: Context): LoginRepository {
        val store = SessionStore(context)
        return LoginRepository(
            client = com.water.widget.plugin.weilai.api.WeilaiApiClient(
                tokenProvider = { store.read()?.token },
            ),
            sessionStore = store,
        )
    }
}
