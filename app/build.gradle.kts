plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.custom.liquidwidget"
    compileSdk = 34

    // Khoá ký CỐ ĐỊNH: mọi bản build (máy bạn hay GitHub Actions) đều cùng chữ ký nên cài đè lên bản cũ được,
    // không phải gỡ ứng dụng. Muốn đổi mật khẩu thì đặt biến môi trường LICHAM_STORE_PASS / LICHAM_KEY_PASS.
    signingConfigs {
        create("stable") {
            storeFile = file("lichamwidget.jks")
            storeType = "pkcs12"
            storePassword = System.getenv("LICHAM_STORE_PASS") ?: "lichamwidget"
            keyAlias = "lichamwidget"
            keyPassword = System.getenv("LICHAM_KEY_PASS") ?: "lichamwidget"
        }
    }

    // Số phiên bản tăng theo mỗi lần chạy GitHub Actions để Android luôn chấp nhận là bản cập nhật
    val runNumber = System.getenv("GITHUB_RUN_NUMBER")?.toIntOrNull() ?: 1

    defaultConfig {
        applicationId = "com.custom.liquidwidget"
        minSdk = 26
        targetSdk = 34
        versionCode = 100 + runNumber
        versionName = "6.$runNumber"
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("stable")
        }
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("stable")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.12.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("androidx.work:work-runtime-ktx:2.9.0")
}
