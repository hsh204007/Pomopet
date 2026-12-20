plugins { id("com.android.application") }
android {
    namespace = "com.pomopet.app"
    compileSdk = 34
    defaultConfig { applicationId = "com.pomopet.app"; minSdk = 24; targetSdk = 34; versionCode = 7; versionName = "3.4" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
}
