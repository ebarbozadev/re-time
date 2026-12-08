import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose")
}

val releasePropertiesFile = file(
    providers.environmentVariable("RETIME_SIGNING_PROPERTIES").orNull
        ?: "${System.getProperty("user.home")}/.android/retime-release/keystore.properties"
)
val releaseProperties = Properties().apply {
    if (releasePropertiesFile.isFile) releasePropertiesFile.inputStream().use { load(it) }
}
fun signingValue(environment: String, property: String): String? =
    providers.environmentVariable(environment).orNull?.takeIf { it.isNotBlank() }
        ?: releaseProperties.getProperty(property)?.takeIf { it.isNotBlank() }

val releaseStoreFile = signingValue("RETIME_KEYSTORE_PATH", "storeFile")
val releaseStorePassword = signingValue("RETIME_STORE_PASSWORD", "storePassword")
val releaseKeyAlias = signingValue("RETIME_KEY_ALIAS", "keyAlias")
val releaseKeyPassword = signingValue("RETIME_KEY_PASSWORD", "keyPassword")
val hasReleaseSigning = listOf(
    releaseStoreFile, releaseStorePassword, releaseKeyAlias, releaseKeyPassword
).all { it != null }
val releaseVersionCode = providers.gradleProperty("retimeVersionCode").orElse("1").get()
    .toIntOrNull()?.takeIf { it in 1..2100000000 }
    ?: error("retimeVersionCode must be an integer between 1 and 2100000000.")
val releaseVersionName = providers.gradleProperty("retimeVersionName")
    .orElse("0.1.0-internal.$releaseVersionCode").get()

android {
    namespace = "com.ebarbozadev.retime"
    compileSdk = 36
    defaultConfig {
        applicationId = "com.ebarbozadev.retime"
        minSdk = 26
        targetSdk = 36
        versionCode = releaseVersionCode
        versionName = releaseVersionName
    }
    signingConfigs {
        if (hasReleaseSigning) {
            create("upload") {
                storeFile = file(requireNotNull(releaseStoreFile))
                storePassword = releaseStorePassword
                keyAlias = releaseKeyAlias
                keyPassword = releaseKeyPassword
            }
        }
    }
    buildTypes {
        getByName("debug") {
            applicationIdSuffix = ".dev"
            versionNameSuffix = "-dev"
        }
        getByName("release") {
            isDebuggable = false
            if (hasReleaseSigning) signingConfig = signingConfigs.getByName("upload")
        }
    }
    buildFeatures { compose = true }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

val validateReleaseSigning by tasks.registering {
    doLast {
        check(hasReleaseSigning) {
            "Release signing is missing. Configure the protected keystore.properties file or RETIME signing environment variables."
        }
        check(file(requireNotNull(releaseStoreFile)).isFile) { "Release keystore file not found." }
    }
}
tasks.matching { it.name == "preReleaseBuild" }.configureEach {
    dependsOn(validateReleaseSigning)
}

kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }
dependencies {
    testImplementation("junit:junit:4.13.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.work:work-runtime-ktx:2.10.5")
    implementation(project(":shared"))
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation(compose.runtime)
    implementation(compose.ui)
}
