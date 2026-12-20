plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.beimao.dcp"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.beimao.dcp"
        minSdk = 26          // setOrganizationName 作为设备所有者从 Android 8.0 (API 26) 起可用
        targetSdk = 34
        versionCode = 6
        versionName = "2.1"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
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
        aidl = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    // Material Design 3 组件与主题
    implementation("com.google.android.material:material:1.12.0")

    // Shizuku API：
    // - api：Shizuku 权限、UserServiceArgs、bindUserService 等客户端接口
    // - provider：ShizukuProvider，负责从 Shizuku 服务接收 Binder（其清单会自动合并 API_V23 权限）
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}