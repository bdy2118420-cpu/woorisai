// 🔵 파일 이름: build.gradle.kts (Module :app)
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("androidx.navigation.safeargs.kotlin") // ◀◀ 수정됨: version... apply false 삭제, 순서 변경
    id("com.google.gms.google-services")
}

android {
    namespace = "com.team6.woorisai"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.team6.woorisai"
        minSdk = 26
        targetSdk = 34
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        resValue("string", "kasi_api_key", "\"928d1e963194edff11b0a2e31638f51e5d932c3b12115caedd4923309932026c\"")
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
        sourceCompatibility = JavaVersion.VERSION_1_8
        targetCompatibility = JavaVersion.VERSION_1_8
    }
    kotlinOptions {
        jvmTarget = "1.8"
    }
    buildFeatures {
        viewBinding = true
    }
}

dependencies {
    // Retrofit (네트워킹)
    implementation("com.squareup.retrofit2:retrofit:2.9.0")
    // Retrofit XML 파서 (API가 XML을 반환하므로)
    implementation("com.squareup.retrofit2:converter-simplexml:2.9.0")
    // OkHttp 로깅 (디버깅용)
    implementation("com.squareup.okhttp3:logging-interceptor:4.10.0")

    // TFLite (모델 실행)
    implementation("org.tensorflow:tensorflow-lite:2.9.0")

    // ViewModel (아키텍처)
    implementation("androidx.lifecycle:lifecycle-viewmodel-ktx:2.6.2")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.6.2")
    implementation("androidx.fragment:fragment-ktx:1.6.2") // (findNavController() 사용)

    implementation("androidx.core:core-ktx:1.9.0")
    implementation("androidx.appcompat:appcompat:1.6.1")
    implementation("com.google.android.material:material:1.11.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.navigation:navigation-fragment-ktx:2.7.7")
    implementation("androidx.navigation:navigation-ui-ktx:2.7.7")
    implementation(libs.androidx.activity)
    testImplementation("junit:junit:4.13.2")
    androidTestImplementation("androidx.test.ext:junit:1.1.5")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.5.1")
    implementation(platform("com.google.firebase:firebase-bom:33.1.1"))

    // Firebase Authentication (인증) 라이브러리
    implementation("com.google.firebase:firebase-auth-ktx")

    implementation("com.google.firebase:firebase-firestore-ktx")
}