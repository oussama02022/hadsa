plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
}

android {
    namespace = "app.hadsa"
    compileSdk = 36

    defaultConfig {
        applicationId = "app.hadsa"
        minSdk = 26
        targetSdk = 36
        // رقم تشغيل CI يرتفع في كل بناء، فيُقبل التحديث فوق النسخة السابقة ويُعرف أي بناء هذا.
        val run = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1
        val sha = System.getenv("GITHUB_SHA")?.take(7) ?: "local"
        versionCode = run
        versionName = "0.1.0-alpha.$run"
        buildConfigField("String", "BUILD_ID", "\"#$run · $sha\"")
    }

    // مفتاح debug ثابت (كلمة السر المعروفة «android»، لا قيمة له سوى توقيع نسخ التجربة).
    // بدونه يولّد كل بناء CI مفتاحاً جديداً ويرفض أندرويد التحديث فوق النسخة المثبّتة.
    // لا يُستعمل أبداً للإصدار الحقيقي.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.activity.compose)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.foundation)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.compose.material3)

    testImplementation(libs.junit)
    testImplementation(libs.org.json)
}
