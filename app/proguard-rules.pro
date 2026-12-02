# 插件 R8 规则
#
# 本插件没有反射、没有 JNI 回调、没有运行时注解扫描，理论上不需要 keep。
# 这里只保留两类「R8 推断不出来」的东西：

# 1. AIDL 生成的 Stub 通过 binder 跨进程调用，方法名不在本进程的调用图里。
-keep class com.water.widget.plugin.IPluginService { *; }
-keep class com.water.widget.plugin.IPluginService$Stub { *; }
-keep class com.water.widget.plugin.IPluginService$Stub$Proxy { *; }

# 2. 插件服务与 Activity 由宿主的 PackageManager / Intent 按类名拉起。
-keep class com.water.widget.plugin.weilai.WeilaiPluginService { *; }
-keep class com.water.widget.plugin.weilai.WeilaiActivity { *; }
-keep class com.water.widget.plugin.weilai.ScanActivity { *; }
-keep class com.water.widget.plugin.weilai.PayWebActivity { *; }

# 3. WebView 里可能被页面 JS 回调到的原生方法名。
#    收银台不注入 JS 桥，但 WebViewClient 的方法名保留便于崩溃栈定位。
-keepclassmembers class * extends android.webkit.WebViewClient {
    public *;
}

# 3. CameraX 内部有按类名查找的配置提供者（Camera2Config$DefaultProvider），
#    被 manifest 的 meta-data 字符串引用。
-keep class androidx.camera.camera2.** { *; }
-keep class androidx.camera.core.impl.** { *; }

# 4. 保留行号，崩溃栈才有意义。
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
