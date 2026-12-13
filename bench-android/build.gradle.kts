// B-57: the device pass on the attached phone. `scripts/device-bench.sh install`, then `run` (the frame benchmark, its
// logs pulled) or `kit` (the whole sample, to walk by finger). Not the kit and not a sample: a harness, never published.
plugins {
    alias(wip.plugins.androidApplication)
    // No `org.jetbrains.kotlin.android`: since AGP 9 the Android plugin brings Kotlin itself.
    alias(wip.plugins.composeCompiler)
    id("io.github.youndie.sborka.lint")
}

android {
    namespace = "io.github.youndie.field.bench.android"
    compileSdk {
        version =
            release(
                libs.versions.android.compileSdk
                    .get()
                    .toInt(),
            ) {
                minorApiLevel =
                    libs.versions.android.compileSdkMinor
                        .get()
                        .toInt()
            }
    }

    defaultConfig {
        applicationId = "io.github.youndie.field.bench"
        // A harness for one phone, and what it reads off the platform takes 31: a frame's deadline and its GPU time.
        minSdk = 31
        targetSdk =
            libs.versions.android.compileSdk
                .get()
                .toInt()
        versionCode = 1
        versionName = "0.1"
    }

    buildFeatures { compose = true }

    // Release with R8, because a debuggable Compose app runs paths no user does and any frame time would be meaningless.
    // Signed with the debug key: it is installed by hand onto one phone, never shipped.
    buildTypes {
        getByName("release") {
            isMinifyEnabled = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            signingConfig = signingConfigs.getByName("debug")
        }
    }
}

kotlin {
    compilerOptions {
        // The swell scene sends the medium's success event, which no component sends yet: the host reads the kit's
        // host as a friend, as the module's own tests do. A harness, and nothing it builds is published. The path is
        // the jar AGP compiles against.
        val core = project(":field-core").layout.buildDirectory
        freeCompilerArgs.add(
            core
                .file(
                    "intermediates/compile_library_classes_jar/androidMain/bundleAndroidMainClassesToCompileJar/classes.jar",
                ).map { "-Xfriend-paths=${it.asFile.absolutePath}" },
        )
    }
}

dependencies {
    implementation(project(":field-core"))
    implementation(project(":sample"))
    implementation(wip.compose.runtime)
    implementation(wip.compose.foundation)
    implementation(wip.compose.ui)
    implementation(libs.androidx.activity.compose)
}
