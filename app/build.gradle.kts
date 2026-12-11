plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.hilt)
    alias(libs.plugins.ksp)
}

android {
    namespace = "com.example.periodvibe"
    compileSdk = 36

    defaultConfig {
        applicationId = "com.example.periodvibe"
        minSdk = 31
        targetSdk = 36
        versionCode = 103
        versionName = "1.70.0"

        testInstrumentationRunner = "com.example.periodvibe.HiltTestRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
        isCoreLibraryDesugaringEnabled = true
    }
    buildFeatures {
        compose = true
    }
    testOptions {
        unitTests.isReturnDefaultValues = true
    }
    // Hilt 聚合任务保持开启（Hilt 2.40+ 默认值）。关掉会让每次改文件都全量重跑 KSP、
    // 连带整模块 Kotlin 重编译，单文件增量编译从 ~4s 退化到 ~35s。
    //noinspection WrongGradleMethod
    hilt {
        enableAggregatingTask = true
    }
}

composeCompiler {
    stabilityConfigurationFiles.add(
        rootProject.layout.projectDirectory.file("compose_compiler_config.conf")
    )
}

dependencies {

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.ui)
    implementation(libs.androidx.ui.graphics)
    implementation(libs.androidx.ui.tooling.preview)
    implementation("androidx.compose.material3:material3:1.5.0-alpha18")
    implementation("androidx.compose.material3:material3-window-size-class:1.5.0-alpha18")
    implementation(libs.androidx.material.icons.extended)
    implementation(libs.androidx.foundation)
    implementation(libs.androidx.graphics.shapes)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    implementation(libs.androidx.navigation3.runtime)
    implementation(libs.androidx.navigation3.ui)
    implementation(libs.androidx.lifecycle.viewmodel.navigation3)
    // 设置页 list/detail 双栏：Navigation 3 的 Scene 策略（替代原先自绘的
    // SettingsListDetailSceneStrategy），理由与版本约束见 libs.versions.toml
    implementation(libs.androidx.material3.adaptive.navigation3)
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    ksp(libs.hilt.compiler)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation("androidx.security:security-crypto:1.1.0")
    implementation("androidx.biometric:biometric:1.1.0")
    implementation(libs.gson)
    implementation(libs.glance.appwidget)
    implementation(libs.glance.material3)
    // Baseline Profile 的安装器：Compose 传递依赖已带（1.4.0），显式声明钉住版本——
    // src/main/baseline-prof.txt 的规则靠它在首次启动后落进 ART（AOT 编译冷启动路径）
    implementation(libs.androidx.profileinstaller)
    coreLibraryDesugaring("com.android.tools:desugar_jdk_libs:2.1.4")
    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.turbine)
    testImplementation(libs.androidx.arch.core.testing)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.test.runner)
    androidTestImplementation(libs.hilt.android.testing)
    kspAndroidTest(libs.hilt.compiler)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.ui.test.junit4)
    debugImplementation(libs.androidx.ui.tooling)
    debugImplementation(libs.androidx.ui.test.manifest)
}
