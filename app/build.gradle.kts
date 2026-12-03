plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
}

/**
 * Firebase (notifikasi): baca app/google-services.json lalu jadikan string resource
 * (google_app_id, google_api_key, dll.) yang dibaca Firebase saat aplikasi dibuka.
 * Cara ini menggantikan plugin com.google.gms.google-services.
 * Kalau file belum ada, aplikasi tetap bisa di-build, hanya tanpa notifikasi.
 */
@Suppress("UNCHECKED_CAST")
fun bacaFirebase(file: File, paket: String): Map<String, String> {
    val json = groovy.json.JsonSlurper().parse(file) as Map<String, Any?>
    val project = json["project_info"] as Map<String, Any?>
    val client = (json["client"] as List<Map<String, Any?>>).firstOrNull {
        val info = it["client_info"] as Map<String, Any?>
        (info["android_client_info"] as Map<String, Any?>)["package_name"] == paket
    } ?: error("google-services.json belum berisi aplikasi $paket. Daftarkan package ini di Firebase Console.")
    val info = client["client_info"] as Map<String, Any?>
    val apiKey = (client["api_key"] as List<Map<String, Any?>>).first()["current_key"] as String
    val hasil = mutableMapOf(
        "google_app_id" to info["mobilesdk_app_id"] as String,
        "gcm_defaultSenderId" to project["project_number"] as String,
        "project_id" to project["project_id"] as String,
        "google_api_key" to apiKey,
    )
    (project["storage_bucket"] as String?)?.let { hasil["google_storage_bucket"] = it }
    return hasil
}

android {
    namespace = "com.example.pilahin"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.example.pilahin"
        minSdk = 24
        targetSdk = 36
        versionCode = 1
        versionName = "1.0"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

        val firebaseJson = file("google-services.json")
        if (firebaseJson.exists()) {
            bacaFirebase(firebaseJson, "com.example.pilahin").forEach { (nama, nilai) ->
                resValue("string", nama, nilai)
            }
        } else {
            logger.warn("google-services.json belum ada: notifikasi Firebase tidak aktif")
        }
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    buildFeatures {
        compose = true
        resValues = true   // untuk konfigurasi Firebase dari google-services.json
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_11
        targetCompatibility = JavaVersion.VERSION_11
    }
}

dependencies {
    implementation(libs.androidx.activity.ktx)
    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.constraintlayout)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.camera.core)
    implementation(libs.androidx.camera.camera2)
    implementation(libs.androidx.camera.lifecycle)
    implementation(libs.androidx.camera.view)
    implementation(libs.coil.compose)
    implementation(libs.androidx.credentials)
    implementation(libs.androidx.credentials.play.services.auth)
    implementation(libs.googleid)
    implementation(libs.material)
    implementation(libs.play.services.location)
    implementation(libs.osmdroid.android)
    implementation(platform(libs.firebase.bom))
    implementation(libs.firebase.messaging)
    testImplementation(libs.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.junit)
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.navigation.compose)
    debugImplementation(libs.androidx.compose.ui.tooling)
}