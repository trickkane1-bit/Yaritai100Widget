plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}
android {
    namespace = "com.ityu.yaritai100"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.ityu.yaritai100"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
        // GitHub Actions の Secrets から受け取る（未設定でもビルドは通る）
        val q = "\""
        buildConfigField("String", "API_URL", q + (System.getenv("API_URL") ?: "") + q)
        buildConfigField("String", "API_KEY", q + (System.getenv("API_KEY") ?: "") + q)
    }
    buildFeatures { buildConfig = true }
    signingConfigs {
        // 毎回同じ鍵で署名 → 上書きインストールできる
        create("fixed") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }
    buildTypes {
        debug { signingConfig = signingConfigs.getByName("fixed") }
        release { isMinifyEnabled = false }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}
