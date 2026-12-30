plugins { id("com.android.application") }

val buildCode = providers.gradleProperty("rockyBuildCode").orNull?.toIntOrNull()?.coerceAtLeast(1) ?: 1
android {
    namespace = "de.firetvstick2k2.rockyspeedbrowser"
    compileSdk { version = release(36) { minorApiLevel = 1 } }
    defaultConfig {
        applicationId = "de.firetvstick2k2.rockyspeedbrowser"
        minSdk = 26
        targetSdk = 35
        versionCode = buildCode
        versionName = "0.1.$buildCode"
    }
    // No credential is needed for debug or unit tests. Only the protected
    // release job passes its ephemeral keystore and credentials.
    System.getenv("ANDROID_KEYSTORE_PATH")?.let { keyPath ->
        signingConfigs {
            create("release") {
                storeFile = file(keyPath)
                require(storeFile?.isFile == true) { "Release keystore not found" }
                storePassword = requireNotNull(System.getenv("ANDROID_KEYSTORE_PASSWORD")) { "Release store password missing" }
                keyAlias = requireNotNull(System.getenv("ANDROID_KEY_ALIAS")) { "Release key alias missing" }
                keyPassword = requireNotNull(System.getenv("ANDROID_KEY_PASSWORD")) { "Release key password missing" }
            }
        }
        buildTypes {
            getByName("release") {
                signingConfig = signingConfigs.getByName("release")
                isMinifyEnabled = false
            }
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies {
    implementation("androidx.webkit:webkit:1.13.0")
    testImplementation("junit:junit:4.13.2")
}
