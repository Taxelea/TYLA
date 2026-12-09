plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
android {
    namespace = "com.taxelea.android"
    compileSdk = 35
    defaultConfig { applicationId = "com.taxelea.android"; minSdk = 29; targetSdk = 35; versionCode = 3; versionName = "0.3.0" }
    sourceSets.getByName("main").java.srcDir("../../focus-core/src/main/kotlin")
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
}
