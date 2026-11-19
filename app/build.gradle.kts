import java.util.Properties
import org.gradle.testing.jacoco.tasks.JacocoReport
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.ksp)
    jacoco
}

val localSigning = Properties().apply {
    val propertiesFile = rootProject.file("keystore.properties")
    if (propertiesFile.isFile) propertiesFile.inputStream().use { load(it) }
}
val signingFile = providers.environmentVariable("AQUACHECK_KEYSTORE").orNull
    ?: localSigning.getProperty("storeFile")
val signingStorePassword = providers.environmentVariable("AQUACHECK_STORE_PASSWORD").orNull
    ?: localSigning.getProperty("storePassword")
val signingAlias = providers.environmentVariable("AQUACHECK_KEY_ALIAS").orNull
    ?: localSigning.getProperty("keyAlias")
val signingKeyPassword = providers.environmentVariable("AQUACHECK_KEY_PASSWORD").orNull
    ?: localSigning.getProperty("keyPassword")
val signingConfigured = listOf(signingFile, signingStorePassword, signingAlias, signingKeyPassword).all {
    !it.isNullOrBlank()
}
val apiUrl = providers.gradleProperty("AQUACHECK_API_URL")
    .orElse("http://10.0.2.2:8080/")
    .get()
    .trim()
    .trimEnd('/') + "/"
require(apiUrl.startsWith("https://") || apiUrl.startsWith("http://"))
require(apiUrl.none { it.isWhitespace() || it == '"' || it == '\\' })

android {
    namespace = "cl.duoc.aquacheck"
    compileSdk = 37

    defaultConfig {
        applicationId = "cl.duoc.aquacheck"
        minSdk = 26
        targetSdk = 36
        versionCode = 4
        versionName = "1.4.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        buildConfigField("String", "AQUACHECK_API_URL", "\"$apiUrl\"")
        manifestPlaceholders["aquacheckCleartext"] = apiUrl.startsWith("http://")
    }

    buildTypes.named("debug") {
        enableAndroidTestCoverage = true
    }

    if (signingConfigured) {
        val releaseSigning = signingConfigs.create("release") {
            storeFile = rootProject.file(checkNotNull(signingFile))
            storePassword = signingStorePassword
            keyAlias = signingAlias
            keyPassword = signingKeyPassword
        }
        buildTypes.named("release") {
            signingConfig = releaseSigning
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
    packaging {
        resources.excludes += setOf("/META-INF/{AL2.0,LGPL2.1}")
    }
}

kotlin {
    compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
}

jacoco {
    toolVersion = "0.8.14"
}

tasks.register<JacocoReport>("businessCoverage") {
    dependsOn("testDebugUnitTest")
    executionData.from(layout.buildDirectory.file("jacoco/testDebugUnitTest.exec"))
    executionData.from(layout.buildDirectory.dir("outputs/code_coverage").map { directorio ->
        directorio.asFileTree.matching { include("**/*.ec") }
    })
    sourceDirectories.from("src/main/java")
    classDirectories.from(
        layout.buildDirectory.asFileTree.matching {
            include("intermediates/built_in_kotlinc/debug/compileDebugKotlin/classes/**")
            include("tmp/kotlin-classes/debug/**")
            exclude { entry ->
                val path = entry.path
                !entry.isDirectory && !path.contains("/cl/duoc/aquacheck/domain/") &&
                    !path.contains("/cl/duoc/aquacheck/viewmodel/") &&
                    !(path.contains("/cl/duoc/aquacheck/data/") && entry.name.contains("Repository")) &&
                    !(path.contains("/cl/duoc/aquacheck/weather/") &&
                        (entry.name.contains("Repository") || entry.name.contains("ViewModel")))
            }
        }
    )
    reports {
        html.required = true
        xml.required = true
    }
}

dependencies {
    implementation(libs.androidx.compose.material.icons.extended)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.navigation.compose)

    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.material3)

    implementation(libs.androidx.room.runtime)
    implementation(libs.androidx.room.ktx)
    ksp(libs.androidx.room.compiler)
    implementation(libs.androidx.datastore.preferences)
    implementation(libs.androidx.work.runtime.ktx)

    implementation(libs.coil.compose)
    implementation(libs.retrofit)
    implementation(libs.retrofit.gson)

    testImplementation(libs.junit)
    testImplementation(libs.mockk)
    testImplementation(libs.coroutines.test)
    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.junit)
    androidTestImplementation(libs.androidx.test.runner)
    debugImplementation(libs.androidx.compose.ui.test.manifest)
}
