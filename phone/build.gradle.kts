plugins { id("com.android.application") }
android {
    namespace = "org.lumalan.phone"
    compileSdk = 35
    defaultConfig { applicationId = "org.lumalan.phone"; minSdk = 26; targetSdk = 35; versionCode = 1; versionName = "0.1.0-dev" }
    sourceSets.getByName("main").java.srcDir(rootProject.file("common/src/main/java"))
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    buildTypes { release { isMinifyEnabled = false } }
}
