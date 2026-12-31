import java.security.MessageDigest
plugins { id("com.android.application") }

val engineCoordinate = "org.mozilla.geckoview:geckoview-arm64-v8a:162.0.20261218144139"
val engineSha256 = "969c696efa406e6319cbb0c14e6a9987239cdf7ca149d18590b85bcd43d1d4e9"
val geckoBinary = configurations.create("geckoBinary") {
    isCanBeConsumed = false
    isCanBeResolved = true
    isTransitive = false
}
val buildCode = providers.gradleProperty("rockyGeckoBuildCode").orNull?.toIntOrNull()?.coerceAtLeast(1) ?: 1
android {
    namespace = "de.firetvstick2k2.rockyspeedbrowser.gecko"
    compileSdk { version = release(37) { minorApiLevel = 2 } }
    defaultConfig {
        applicationId = "de.firetvstick2k2.rockyspeedbrowser.gecko"
        minSdk = 26
        targetSdk = 35
        versionCode = buildCode
        versionName = "0.1-gecko.$buildCode"
        ndk { abiFilters += "arm64-v8a" }
    }
    buildTypes { getByName("release") { isMinifyEnabled = false; isDebuggable = false } }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    packaging {
        // Compressed native libraries for the separately installed ARM64 test APK.
        jniLibs { useLegacyPackaging = true }
        resources.merges += setOf("META-INF/LICENSE", "META-INF/LICENSE.txt", "META-INF/NOTICE", "META-INF/NOTICE.txt", "META-INF/DEPENDENCIES")
    }
}

dependencies {
    implementation(engineCoordinate)
    add(geckoBinary.name, "$engineCoordinate@aar")
    testImplementation("junit:junit:4.13.2")
}
tasks.register("verifyGeckoBinary") {
    inputs.files(geckoBinary)
    doLast {
        val aar = geckoBinary.singleFile
        val digest = MessageDigest.getInstance("SHA-256")
        aar.inputStream().use { input ->
            val buffer = ByteArray(65536)
            while (true) {
                val n = input.read(buffer)
                if (n < 0) break
                digest.update(buffer, 0, n)
            }
        }
        val actual = digest.digest().joinToString("") { "%02x".format(it) }
        check(actual == engineSha256) { "Unexpected GeckoView AAR SHA-256: $actual" }
        check(aar.length() == 94011155L) { "Unexpected GeckoView AAR size" }
        println("Verified official GeckoView ARM64 release: ${aar.length()} bytes, $actual")
    }
}
tasks.configureEach { if (name == "preBuild") dependsOn("verifyGeckoBinary") }
