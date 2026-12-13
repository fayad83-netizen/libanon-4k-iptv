plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

android {
    namespace = "com.libanon4k.tv"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.libanon4k.tv"
        minSdk = 23
        targetSdk = 34
        versionCode = 9
        versionName = "1.2.3"
        // Android TV: no touchscreen required (declared in the manifest too)
    }

    // توقيع ثابت لنسخ التجربة: بدون هذا يولّد كل جهاز بناء (GitHub Actions)
    // مفتاح debug جديداً، فيرفض التلفاز تثبيت النسخة الجديدة فوق القديمة
    // برسالة «حزمة التثبيت تتعارض مع حزمة حالية». هذا مفتاح تجربة فقط
    // (كلمة المرور القياسية android) وليس مفتاح إصدار نهائي.
    signingConfigs {
        create("stableDebug") {
            storeFile = file("debug.keystore")
            storeType = "PKCS12"
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
        debug {
            // حزمة تجربة جديدة (.test بدل .debug): النسخ السابقة وُقّعت
            // بمفاتيح مختلفة وبقيت على التلفاز فتعارض التثبيت. الاسم
            // الجديد يُثبّت حتى لو بقيت النسخة القديمة، والتوقيع الثابت
            // أعلاه يجعل كل التحديثات القادمة تُثبّت فوقها مباشرة.
            applicationIdSuffix = ".test"
            signingConfig = signingConfigs.getByName("stableDebug")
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
    }
    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.09.00")
    implementation(composeBom)
    androidTestImplementation(composeBom)

    // Core + Activity
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.4")
    implementation("androidx.navigation:navigation-compose:2.7.7")

    // Compose for TV — 10-foot UI, D-pad focus handling
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.tv:tv-material:1.0.0")
    implementation("androidx.tv:tv-foundation:1.0.0")

    // Media3 ExoPlayer — playback (HLS / DASH / TS / RTMP via progressive source)
    implementation("androidx.media3:media3-exoplayer:1.3.1")
    implementation("androidx.media3:media3-exoplayer-hls:1.3.1")
    implementation("androidx.media3:media3-exoplayer-dash:1.3.1")
    implementation("androidx.media3:media3-ui:1.3.1")
    implementation("androidx.media3:media3-common:1.3.1")

    // Room — favourites, continue-watching, playlists, PIN lock (local only)
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    // QR code for phone entry (scan with phone camera to enter server data)
    implementation("com.google.zxing:core:3.5.3")

    // Images (channel logos / posters)
    implementation("io.coil-kt:coil-compose:2.7.0")

    // Networking (M3U / Xtream / XMLTV EPG over HTTP)
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // Tests
    testImplementation("junit:junit:4.13.2")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.8.1")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.test.espresso:espresso-core:3.6.1")
}
