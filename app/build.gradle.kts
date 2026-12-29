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
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}
dependencies { testImplementation("junit:junit:4.13.2") }
