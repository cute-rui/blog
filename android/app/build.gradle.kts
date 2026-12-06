plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.android)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.ksp)
    alias(libs.plugins.hilt)
}

// Release signing comes only from the environment. CI decodes KEYSTORE_BASE64
// into KEYSTORE_FILE and passes KEY_ALIAS, KEYSTORE_PASSWORD, and KEY_PASSWORD.
// A local build with none of these set stays unsigned. A partial set fails closed.
val releaseKeystorePath = System.getenv("KEYSTORE_FILE").orEmpty()
val releaseKeyAlias = System.getenv("KEY_ALIAS").orEmpty()
val releaseStorePassword = System.getenv("KEYSTORE_PASSWORD").orEmpty()
val releaseKeyPassword = System.getenv("KEY_PASSWORD").orEmpty()
val releaseSigningValues = listOf(
    "KEYSTORE_FILE" to releaseKeystorePath,
    "KEY_ALIAS" to releaseKeyAlias,
    "KEYSTORE_PASSWORD" to releaseStorePassword,
    "KEY_PASSWORD" to releaseKeyPassword,
)
val missingReleaseSigning = releaseSigningValues.filter { it.second.isEmpty() }.map { it.first }
if (missingReleaseSigning.isNotEmpty() && missingReleaseSigning.size < releaseSigningValues.size) {
    throw GradleException(
        "Release signing needs KEYSTORE_FILE, KEY_ALIAS, KEYSTORE_PASSWORD, and KEY_PASSWORD.",
    )
}
val releaseSigningEnabled = missingReleaseSigning.isEmpty()
if (releaseSigningEnabled && !file(releaseKeystorePath).isFile) {
    throw GradleException("KEYSTORE_FILE is not a readable PKCS#12 keystore.")
}

android {
    namespace = "blog.writer"
    compileSdk = 36

    defaultConfig {
        applicationId = "blog.writer"
        minSdk = 29
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.0"
    }

    if (releaseSigningEnabled) {
        signingConfigs {
            create("release") {
                storeFile = file(releaseKeystorePath)
                storeType = "PKCS12"
                keyAlias = releaseKeyAlias
                storePassword = releaseStorePassword
                keyPassword = releaseKeyPassword
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            if (releaseSigningEnabled) {
                signingConfig = signingConfigs.getByName("release")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    buildFeatures {
        compose = true
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets.named("main") {
        kotlin.srcDir("$rootDir/../md2wx/bindings/kotlin")
        jniLibs.srcDir("$rootDir/../md2wx/jniLibs")
        assets.srcDir("$rootDir/core/copy/src/main/resources")
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}

dependencies {
    implementation(project(":core:copy"))
    implementation(project(":core:content"))
    implementation(project(":core:editor"))
    implementation(project(":core:render"))
    implementation(project(":core:sync"))
    implementation(project(":core:ai"))
    implementation(project(":core:search"))
    implementation(project(":core:crypto"))
    implementation(project(":core:egress"))

    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.foundation)
    implementation(libs.compose.material3)
    implementation(libs.compose.ui.tooling.preview)
    debugImplementation(libs.compose.ui.tooling)

    implementation(libs.activity.compose)
    implementation(libs.lifecycle.viewmodel.compose)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.navigation.compose)
    implementation(libs.hilt.android)
    implementation(libs.hilt.navigation.compose)
    ksp(libs.hilt.compiler)
    implementation(libs.room.runtime)
    implementation(libs.room.ktx)
    ksp(libs.room.compiler)
    implementation(libs.datastore)
    implementation(libs.okhttp)
    implementation(libs.okhttp.sse)
    implementation(libs.serialization.json)
    implementation(libs.coroutines.android)
    implementation(libs.browser)
    implementation("net.java.dev.jna:jna:5.17.0@aar")
}
