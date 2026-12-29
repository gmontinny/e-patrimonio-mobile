import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import java.io.File

plugins {
    alias(libs.plugins.kotlinMultiplatform)
    alias(libs.plugins.androidApplication)
    alias(libs.plugins.composeMultiplatform)
    alias(libs.plugins.composeCompiler)
    alias(libs.plugins.kotlinSerialization)
    alias(libs.plugins.sqldelight)
}

fun parseDotEnv(file: File): Map<String, String> {
    if (!file.exists() || !file.isFile) return emptyMap()
    val result = linkedMapOf<String, String>()
    file.readLines(Charsets.UTF_8).forEach { rawLine ->
        val line = rawLine.trim()
        if (line.isEmpty() || line.startsWith("#")) return@forEach
        val sep = line.indexOf('=')
        if (sep <= 0) return@forEach
        val key = line.substring(0, sep).trim()
        var value = line.substring(sep + 1).trim()
        if ((value.startsWith("\"") && value.endsWith("\"") && value.length >= 2) ||
            (value.startsWith("'") && value.endsWith("'") && value.length >= 2)
        ) {
            value = value.substring(1, value.length - 1)
        }
        result[key] = value
    }
    return result
}

val envFileName = (project.findProperty("envFile") as String?)?.trim().takeUnless { it.isNullOrEmpty() } ?: ".env"
val dotEnvExampleMap = parseDotEnv(rootProject.file(".env.example"))
val dotEnvActiveMap = parseDotEnv(rootProject.file(envFileName))

fun resolveEnv(key: String, fallback: String): String {
    val fromGradleProp = (project.findProperty(key) as String?)?.trim()
    if (!fromGradleProp.isNullOrEmpty()) return fromGradleProp
    val fromOsEnv = System.getenv(key)?.trim()
    if (!fromOsEnv.isNullOrEmpty()) return fromOsEnv
    val fromActiveFile = dotEnvActiveMap[key]?.trim()
    if (!fromActiveFile.isNullOrEmpty()) return fromActiveFile
    val fromExample = dotEnvExampleMap[key]?.trim()
    if (!fromExample.isNullOrEmpty()) return fromExample
    return fallback
}

fun escapeKtString(value: String): String =
    value.replace("\\", "\\\\").replace("\"", "\\\"").replace("$", "\\$")

val resolvedEnvName = resolveEnv("EPATRIMONIO_ENV_NAME", "dev")
val resolvedApiBaseUrl = resolveEnv("EPATRIMONIO_API_BASE_URL", "http://10.0.2.2:8080/api/v1/")
val resolvedTilesBaseUrl = resolveEnv("EPATRIMONIO_TILES_BASE_URL", "http://10.0.2.2:3000")

val generateAppEnvConfig by tasks.registering {
    val outputDir = layout.buildDirectory.dir("generated/env/commonMain/kotlin")
    inputs.property("envName", resolvedEnvName)
    inputs.property("apiBaseUrl", resolvedApiBaseUrl)
    inputs.property("tilesBaseUrl", resolvedTilesBaseUrl)
    outputs.dir(outputDir)

    doLast {
        val pkgDir = outputDir.get().asFile.resolve("br/gov/mt/saude/cuiaba/e_patrimonio/config")
        pkgDir.mkdirs()
        pkgDir.resolve("AppEnvConfig.kt").writeText(
            """
            |package br.gov.mt.saude.cuiaba.e_patrimonio.config
            |
            |/**
            | * Configurações de ambiente geradas em tempo de compilação a partir de `.env` / `.env.example`,
            | * variáveis de ambiente do SO ou propriedades `-P` do Gradle.
            | */
            |object AppEnvConfig {
            |    const val ENV_NAME: String = "${escapeKtString(resolvedEnvName)}"
            |    const val DEFAULT_API_BASE_URL: String = "${escapeKtString(resolvedApiBaseUrl)}"
            |    const val DEFAULT_TILES_BASE_URL: String = "${escapeKtString(resolvedTilesBaseUrl)}"
            |}
            |""".trimMargin(),
            Charsets.UTF_8
        )
    }
}

tasks.matching { it.name == "prepareKotlinIdeaImport" }.configureEach {
    dependsOn(generateAppEnvConfig)
}

kotlin {
    compilerOptions {
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    androidTarget {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
        }
    }

    listOf(
        iosX64(),
        iosArm64(),
        iosSimulatorArm64()
    ).forEach { iosTarget ->
        iosTarget.binaries.framework {
            baseName = "ComposeApp"
            isStatic = true
        }
    }

    sourceSets {
        androidMain.dependencies {
            implementation(compose.preview)
            implementation(libs.androidx.core.ktx)
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.ktor.client.okhttp)
            implementation(libs.sqldelight.android.driver)
            implementation(libs.androidx.camera.core)
            implementation(libs.androidx.camera.camera2)
            implementation(libs.androidx.camera.lifecycle)
            implementation(libs.androidx.camera.view)
            implementation(libs.androidx.camera.mlkit.vision)
            implementation(libs.mlkit.barcode.scanning)
            implementation(libs.guava)
            implementation(libs.androidx.security.crypto)
            implementation(libs.play.services.location)
            implementation(libs.maplibre.android.sdk)
        }

        commonMain {
            kotlin.srcDir(generateAppEnvConfig)
            dependencies {
                implementation(compose.runtime)
                implementation(compose.foundation)
                implementation(compose.material3)
                implementation(compose.materialIconsExtended)
                implementation(compose.ui)
                implementation(compose.components.resources)
                implementation(compose.components.uiToolingPreview)

                implementation(libs.jetbrains.lifecycle.viewmodel.compose)
                implementation(libs.jetbrains.lifecycle.runtime.compose)
                implementation(libs.jetbrains.navigation.compose)

                implementation(libs.kotlinx.coroutines.core)
                implementation(libs.kotlinx.serialization.json)

                implementation(libs.ktor.client.core)
                implementation(libs.ktor.client.content.negotiation)
                implementation(libs.ktor.serialization.kotlinx.json)
                implementation(libs.ktor.client.logging)

                implementation(libs.sqldelight.runtime)
                implementation(libs.sqldelight.coroutines)
            }
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        iosMain.dependencies {
            implementation(libs.ktor.client.darwin)
            implementation(libs.sqldelight.native.driver)
        }
    }
}

android {
    namespace = "br.gov.mt.saude.cuiaba.e_patrimonio"
    compileSdk = 35

    defaultConfig {
        applicationId = "br.gov.mt.saude.cuiaba.e_patrimonio"
        minSdk = 24
        targetSdk = 35
        versionCode = 2
        versionName = "2.0.0"
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro"
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
}

sqldelight {
    databases {
        create("EPatrimonioDatabase") {
            packageName.set("br.gov.mt.saude.cuiaba.e_patrimonio.db")
        }
    }
}

compose.resources {
    publicResClass = false
    packageOfResClass = "br.gov.mt.saude.cuiaba.e_patrimonio.resources"
    generateResClass = auto
}

dependencies {
    debugImplementation(compose.uiTooling)
}

configurations.configureEach {
    if (name.contains("Metadata", ignoreCase = true)) {
        resolutionStrategy.eachDependency {
            if (requested.group == "org.jetbrains.kotlin" && requested.name.startsWith("kotlin-stdlib")) {
                useVersion(libs.versions.kotlin.get())
                because("Alinhar KLIB metadata de commonMain à versão do compilador Kotlin do projeto")
            }
        }
    }
}
