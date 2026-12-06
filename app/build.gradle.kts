plugins { id("com.android.application") version "8.7.3"; id("org.jetbrains.kotlin.android") version "2.0.21" }
android { namespace = "com.tudobol.mobile"; compileSdk = 35
compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
defaultConfig { applicationId = "com.tudobol.mobile"; minSdk = 29; targetSdk = 35; versionCode = 1; versionName = "0.1-alpha" }
}
kotlin { jvmToolchain(17) }
