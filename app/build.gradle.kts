plugins { id("com.android.application") version "8.7.3"; id("org.jetbrains.kotlin.android") version "2.0.21" }
android { namespace = "com.tudobol.mobile"; compileSdk = 35
compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
signingConfigs { create("distribution") { storeFile = file(System.getenv("TUDOBOL_KEYSTORE") ?: "distribution.jks"); storePassword = System.getenv("TUDOBOL_KEY_PASSWORD"); keyAlias = "tudobol"; keyPassword = System.getenv("TUDOBOL_KEY_PASSWORD") } }
buildTypes { getByName("debug") { if(System.getenv("TUDOBOL_KEYSTORE") != null) signingConfig = signingConfigs.getByName("distribution") } }
defaultConfig { applicationId = "com.tudobol.mobile"; minSdk = 29; targetSdk = 35; versionCode = (System.getenv("TUDOBOL_BUILD") ?: "2").toInt(); versionName = "0.2-alpha."+versionCode }
}
kotlin { jvmToolchain(17) }

dependencies { implementation("androidx.webkit:webkit:1.12.1") }
