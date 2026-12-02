import groovy.json.JsonSlurper
import java.net.URI
import java.util.Base64
import java.util.Locale
import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.compose.compiler)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.compose.screenshot)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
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

val storeRelease = providers.gradleProperty("storeRelease").orNull?.toBooleanStrict() ?: false
val privateRelease = providers.gradleProperty("privateRelease").orNull?.toBooleanStrict() ?: false
require(!storeRelease || !privateRelease) { "Select either storeRelease or privateRelease." }
val signedRelease = storeRelease || privateRelease
val releaseStoreFile = providers.environmentVariable("ANDROID_RELEASE_STORE_FILE").orNull
    ?.takeIf(String::isNotBlank)?.let(rootProject::file)
val releaseStorePassword = providers.environmentVariable("ANDROID_RELEASE_STORE_PASSWORD").orNull
val releaseKeyAlias = providers.environmentVariable("ANDROID_RELEASE_KEY_ALIAS").orNull
val releaseKeyPassword = providers.environmentVariable("ANDROID_RELEASE_KEY_PASSWORD").orNull

if (storeRelease) {
    val host = supabaseUri?.host?.lowercase(Locale.ROOT)?.trimEnd('.').orEmpty()
    require(supabaseUri?.scheme == "https" && '.' in host && !host.endsWith(".localhost") &&
        !host.endsWith(".local") && host.any(Char::isLetter)) {
        "Store release requires a non-local HTTPS SUPABASE_URL and its publishable key."
    }
    require(vivoPushAppId.isNotBlank() && mipushAppId.isNotBlank()) {
        "Store release requires both vivo and Xiaomi client push configuration."
    }
}
if (privateRelease) {
    require(supabaseUri != null) {
        "Private release requires SUPABASE_URL and SUPABASE_PUBLISHABLE_KEY."
    }
}
if (signedRelease) {
    require(releaseStoreFile?.isFile == true && !releaseStorePassword.isNullOrEmpty() &&
        !releaseKeyAlias.isNullOrBlank() && !releaseKeyPassword.isNullOrEmpty()) {
        "Signed release requires ANDROID_RELEASE_STORE_FILE, ANDROID_RELEASE_STORE_PASSWORD, " +
            "ANDROID_RELEASE_KEY_ALIAS and ANDROID_RELEASE_KEY_PASSWORD."
    }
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

    if (signedRelease) {
        signingConfigs.create("distributionRelease") {
            storeFile = releaseStoreFile
            storePassword = releaseStorePassword
            keyAlias = releaseKeyAlias
            keyPassword = releaseKeyPassword
        }
    }

    buildTypes {
        release {
            if (signedRelease) signingConfig = signingConfigs.getByName("distributionRelease")
            if (localSupabase && !privateRelease) {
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

room {
    schemaDirectory("$projectDir/schemas")
}

androidComponents {
    onVariants { variant ->
        if (privateRelease && localSupabase && variant.buildType == "release") {
            variant.sources.manifests?.addStaticManifestFile("src/privateRelease/AndroidManifest.xml")
        }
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
    implementation(libs.supabase.storage)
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
    implementation(libs.androidx.room.runtime)
    ksp(libs.androidx.room.compiler)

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
