import groovy.json.JsonSlurper
import java.net.URI
import java.util.Base64
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.screenshot)
}

val localProperties = Properties().apply {
    val localFile = rootProject.file("local.properties")
    if (localFile.isFile) localFile.inputStream().use(::load)
}

fun clientSetting(name: String): String =
    (providers.environmentVariable(name).orNull ?: localProperties.getProperty(name)).orEmpty().trim()

fun buildConfigLiteral(value: String): String = "\"" + value
    .replace("\\", "\\\\").replace("\"", "\\\"").replace("\r", "\\r").replace("\n", "\\n") + "\""

val supabaseUrl = clientSetting("SUPABASE_URL")
val supabaseKey = clientSetting("SUPABASE_PUBLISHABLE_KEY")
require(supabaseUrl.isBlank() == supabaseKey.isBlank()) {
    "Set both SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
}
val supabaseUri = supabaseUrl.takeIf { it.isNotBlank() }?.let {
    runCatching { URI(it) }.getOrElse { error("Invalid SUPABASE_URL.") }
}
val localSupabase = supabaseUri?.scheme == "http" &&
    supabaseUri.host in setOf("localhost", "127.0.0.1", "10.0.2.2")
require(supabaseUri == null || (
    (supabaseUri.scheme == "https" || localSupabase) && supabaseUri.host != null &&
        supabaseUri.userInfo == null && supabaseUri.query == null && supabaseUri.fragment == null &&
        supabaseUri.path in setOf("", "/")
)) { "SUPABASE_URL must be a project origin using HTTPS or a local debug endpoint." }

fun isPublicSupabaseKey(key: String): Boolean {
    if (key.matches(Regex("sb_publishable_[A-Za-z0-9_-]+"))) return true
    val segments = key.split('.')
    if (segments.size != 3) return false
    val payload = runCatching {
        JsonSlurper().parseText(String(Base64.getUrlDecoder().decode(segments[1]), Charsets.UTF_8))
    }.getOrNull() as? Map<*, *>
    return payload?.get("role") == "anon"
}

require(supabaseKey.isEmpty() || isPublicSupabaseKey(supabaseKey)) {
    "SUPABASE_PUBLISHABLE_KEY must be a publishable key or legacy anon key."
}

val vivoPushAppId = clientSetting("VIVO_PUSH_APP_ID")
val vivoPushAppKey = clientSetting("VIVO_PUSH_APP_KEY")
require((vivoPushAppId.isBlank() && vivoPushAppKey.isBlank()) ||
    (vivoPushAppId.matches(Regex("[0-9]+")) && vivoPushAppKey.matches(Regex("[A-Za-z0-9_-]+")))
) { "Provide a valid VIVO_PUSH_APP_ID and VIVO_PUSH_APP_KEY together." }

val mipushAar = clientSetting("MIPUSH_SDK_AAR").takeIf(String::isNotBlank)
    ?.let(rootProject::file) ?: file("vendor/mipush.aar")
val mipushAppId = clientSetting("MIPUSH_APP_ID")
val mipushAppKey = clientSetting("MIPUSH_APP_KEY")
require((mipushAppId.isBlank() && mipushAppKey.isBlank()) ||
    (mipushAar.isFile && mipushAppId.matches(Regex("[0-9]+")) &&
        mipushAppKey.matches(Regex("[A-Za-z0-9_-]+")))
) { "Provide the official MiPush AAR, MIPUSH_APP_ID and MIPUSH_APP_KEY together." }
require(clientSetting("MIPUSH_SDK_AAR").isBlank() || mipushAar.isFile) {
    "MIPUSH_SDK_AAR must point to the official Mainland China AAR."
}

android {
    namespace = "com.coupleworld.app"
    compileSdk = 37

    defaultConfig {
        applicationId = "com.coupleworld.app"
        minSdk = 28
        targetSdk = 37
        versionCode = 1
        versionName = "0.1.0"

        buildConfigField("String", "SUPABASE_URL", buildConfigLiteral(supabaseUrl))
        buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", buildConfigLiteral(supabaseKey))

        buildConfigField("boolean", "VIVO_PUSH_CONFIGURED", vivoPushAppId.isNotBlank().toString())
        resValue("string", "vivo_push_app_id", vivoPushAppId)
        resValue("string", "vivo_push_app_key", vivoPushAppKey)

        buildConfigField("String", "MIPUSH_APP_ID", buildConfigLiteral(mipushAppId))
        buildConfigField("String", "MIPUSH_APP_KEY", buildConfigLiteral(mipushAppKey))

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables.useSupportLibrary = true
    }

    buildTypes {
        release {
            if (localSupabase) {
                buildConfigField("String", "SUPABASE_URL", "\"\"")
                buildConfigField("String", "SUPABASE_PUBLISHABLE_KEY", "\"\"")
            }
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
        resValues = true
    }

    packaging {
        resources.excludes += "/META-INF/{AL2.0,LGPL2.1}"
    }

    experimentalProperties["android.experimental.enableScreenshotTest"] = true
}

androidComponents {
    onVariants { variant ->
        val source = if (mipushAar.isFile) "src/mipush/java" else "src/noMipush/java"
        variant.sources.kotlin?.addStaticSourceDirectory(source)
        if (mipushAar.isFile) {
            variant.sources.manifests?.addStaticManifestFile("src/mipush/AndroidManifest.xml")
        }
    }
}

dependencies {
    if (mipushAar.isFile) implementation(files(mipushAar))
    implementation(libs.androidx.work.runtime)
    implementation(platform(libs.supabase.bom))
    implementation(libs.supabase.auth)
    implementation(libs.supabase.postgrest)
    implementation(libs.supabase.realtime)
    implementation(libs.ktor.client.okhttp)
    implementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(platform(libs.androidx.compose.bom))

    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.material.icons)
    implementation(libs.coil.compose)
    implementation(libs.zxing.core)
    implementation(libs.zxing.embedded)
    implementation(libs.vivo.push)

    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.androidx.espresso.core)
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    debugImplementation(libs.androidx.compose.ui.tooling)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
    screenshotTestImplementation(libs.androidx.compose.ui.tooling)
    screenshotTestImplementation(libs.screenshot.validation.api)
}
