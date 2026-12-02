import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.water.widget.plugin.weilai"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "com.water.widget.plugin.weilai"
        minSdk = 33
        targetSdk = 35
        versionCode = 11
        versionName = "1.4.6"

        // 只打 arm64-v8a。宿主 WaterWidget 的 abiFilters 只有 arm64-v8a，
        // 插件多带 x86/x86_64/armeabi-v7a 的 .so 纯属浪费体积。
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }

    signingConfigs {
        getByName("debug") {
            enableV1Signing = true
            enableV2Signing = true
        }
    }

    buildTypes {
        getByName("debug") {
            // 调试包保持不混淆，方便断点。
            isMinifyEnabled = false
        }
        getByName("release") {
            // 交付给宿主的包用 release 变体：非 debuggable，R8 真正生效。
            // 插件最终要装进宿主，体积直接影响宿主；CameraX + Kotlin 标准库
            // 不压缩时 dex 有十几 MB，开 R8 能砍掉大半。
            // 本插件没有反射、没有 JNI 回调、没有运行时注解，manifest 里声明的
            // Activity/Service 由 R8 自动保留，额外 keep 见 proguard-rules.pro。
            //
            // 签名仍用 debug 证书：宿主 PluginImporter 的信任锚就是
            // 597d68…eecd5f 这张 Android Debug 证书（预览阶段设定）。
            isMinifyEnabled = true
            isShrinkResources = true
            signingConfig = signingConfigs.getByName("debug")
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    buildFeatures {
        aidl = true
        buildConfig = true
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(JvmTarget.JVM_17)
        languageVersion.set(KotlinVersion.KOTLIN_2_2)
    }
}

dependencies {
    // 协程。状态管理用手写的 Controller，不用 ViewModel/Lifecycle。
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // W03 扫码：CameraX 只负责取景，解码用 ZXing 纯 Java 实现。
    //
    // 为什么不用 MLKit：
    //   com.google.mlkit:barcode-scanning 是 bundled 版，会带进
    //   libbarhopper_v3.so（arm64 单架构就 4.7 MB）、firebase-components、
    //   datatransport、play-services-basement 和一堆 startup/emoji2 provider。
    //   一个只扫设备码的插件不需要这些。ZXing core 是纯 JVM 字节码，
    //   无 native、无 GMS 依赖，离线可用，体积差一个数量级。
    //
    // 为什么不引 camera-view：
    //   camera-view 只是为了 PreviewView，而它会拖进 appcompat→fragment→
    //   emoji2 整条链，dex 多出好几 MB。这里用 android.view.SurfaceView
    //   自己实现 Preview.SurfaceProvider（见 ScanActivity），效果一样，
    //   依赖少一大截。
    implementation("androidx.camera:camera-core:1.5.3")
    implementation("androidx.camera:camera-camera2:1.5.3")
    implementation("androidx.camera:camera-lifecycle:1.5.3")
    implementation("com.google.zxing:core:3.5.3")

    // 显式钉住 lifecycle-runtime 版本。
    // camera-core 的传递约束会把 lifecycle-runtime 压到 2.0.0，
    // 那个版本里 LifecycleRegistry 没有 currentState 属性，
    // 扫码页手写的 LifecycleOwner 就用不了。2.6.1 是宿主已有版本。
    implementation("androidx.lifecycle:lifecycle-runtime:2.6.1")

    testImplementation("junit:junit:4.13.2")
    testImplementation("org.json:json:20250517")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
}

tasks.withType<Test>().configureEach {
    testLogging {
        events("passed", "failed", "skipped")
    }
}
