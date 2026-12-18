import org.gradle.api.tasks.Copy

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

val ffmpegNative = configurations.create("ffmpegNative") {
    isCanBeResolved = true
    isCanBeConsumed = false
    isTransitive = false
}

dependencies {
    ffmpegNative("org.jellyfin.media3:media3-ffmpeg-decoder:1.9.0+1")
}

val ffmpegJniDir = layout.buildDirectory.dir("ffmpeg-jni")

val extractFfmpegJni = tasks.register<Copy>("extractFfmpegJni") {
    from({
        ffmpegNative.files.map { zipTree(it) }
    }) {
        include("jni/**/*.so")
    }
    into(ffmpegJniDir)
}

fun ByteArray.indexOfBytes(needle: ByteArray): Int {
    if (needle.isEmpty() || size < needle.size) return -1
    outer@ for (i in 0..size - needle.size) {
        for (j in needle.indices) {
            if (this[i + j] != needle[j]) continue@outer
        }
        return i
    }
    return -1
}

val verifyFfmpegApeDecoder = tasks.register("verifyFfmpegApeDecoder") {
    dependsOn(extractFfmpegJni)
    doLast {
        val root = ffmpegJniDir.get().asFile.resolve("jni")
        val sos = root.walkTopDown().filter { it.isFile && it.name == "libffmpegJNI.so" }.toList()
        check(sos.isNotEmpty()) { "libffmpegJNI.so was not extracted from the Jellyfin FFmpeg AAR" }
        val required = listOf(
            "Monkey's Audio",
            "FLAC (Free Lossless Audio Codec)",
            "ALAC (Apple Lossless Audio Codec)",
            "AAC (Advanced Audio Coding)",
        )
        sos.forEach { so ->
            val bytes = so.readBytes()
            required.forEach { name ->
                val needle = name.toByteArray(Charsets.US_ASCII)
                check(bytes.indexOfBytes(needle) >= 0) {
                    "${so.parentFile.name}/${so.name} is missing codec string \"$name\""
                }
            }
        }
    }
}

tasks.matching { it.name == "preBuild" || (it.name.startsWith("merge") && it.name.contains("Jni")) }
    .configureEach { dependsOn(verifyFfmpegApeDecoder) }

android {
    namespace = "app.offline.player"
    compileSdk = 36
    buildToolsVersion = "36.0.0"

    defaultConfig {
        applicationId = "app.offline.player"
        minSdk = 26
        targetSdk = 36
        versionCode = 6
        versionName = "1.0.5"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
        vectorDrawables { useSupportLibrary = true }
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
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
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }

    sourceSets.named("main") {
        jniLibs.srcDir(ffmpegJniDir.map { it.dir("jni") })
    }

    testOptions {
        unitTests.isReturnDefaultValues = true
    }

    lint {
        abortOnError = false
    }
}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17)
        freeCompilerArgs.add("-opt-in=androidx.media3.common.util.UnstableApi")
    }
}

dependencies {
    val media3 = "1.9.4"
    implementation("androidx.core:core-ktx:1.16.0")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("androidx.documentfile:documentfile:1.1.0")
    implementation("androidx.activity:activity-compose:1.10.1")
    implementation(platform("androidx.compose:compose-bom:2026.06.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.9.4")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
    implementation("androidx.navigation:navigation-compose:2.9.5")
    implementation("androidx.room:room-runtime:2.7.2")
    implementation("androidx.room:room-ktx:2.7.2")
    ksp("androidx.room:room-compiler:2.7.2")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.10.2")
    implementation("androidx.media3:media3-exoplayer:$media3")
    implementation("androidx.media3:media3-session:$media3")
    implementation("androidx.media3:media3-datasource:$media3")
    implementation("androidx.media3:media3-extractor:$media3")

    testImplementation("junit:junit:4.13.2")
    debugImplementation("androidx.compose.ui:ui-tooling")
}
