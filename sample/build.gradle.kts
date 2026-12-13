// The sample kit: every component grouped as the design's component pages group them, and later the
// six demo screens of round 2 (B-47). Not published, not a dependency of anything: `./gradlew :sample:run`
// on the desktop, `:sample:wasmJsBrowserDistribution` for the browser.
plugins {
    alias(wip.plugins.kotlinMultiplatform)
    alias(wip.plugins.composeMultiplatform)
    alias(wip.plugins.composeCompiler)
    alias(wip.plugins.androidKotlinMultiplatformLibrary)
    id("io.github.youndie.sborka.kmp")
    id("io.github.youndie.sborka.lint")
}

kotlin {
    // A sample, not a library: sborka's explicit API mode guards a published surface it does not have.
    explicitApi = org.jetbrains.kotlin.gradle.dsl.ExplicitApiMode.Disabled

    jvm("desktop")

    // For `:bench-android` (B-57), which hosts the kit on a phone. A library target: a KMP module has no application.
    android {
        androidResources { enable = true }

        namespace = "io.github.youndie.field.sample"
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
        minSdk =
            libs.versions.android.minSdk
                .get()
                .toInt()
    }

    // The sample on the iOS simulator (B-57), as oldge-ui's B-41: an executable, which `scripts/ios-sample-app.sh` puts in
    // a `.app` with an `Info.plist` and the kit's fonts, so no Xcode project exists. The simulator only.
    iosSimulatorArm64 {
        binaries.executable {
            entryPoint = "io.github.youndie.field.sample.ios.main"
        }
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser { commonWebpackConfig { outputFileName = "sample.js" } }
        binaries.executable()
    }

    sourceSets {
        commonMain.dependencies {
            implementation(project(":field-core"))
            implementation(wip.compose.runtime)
            implementation(wip.compose.foundation)
            implementation(wip.compose.ui)
        }
        getByName("desktopMain").dependencies {
            implementation(compose.desktop.currentOs)
        }
        getByName("desktopTest").dependencies {
            implementation(kotlin("test"))
            implementation(wip.compose.ui.test)
            // The screens' parity reads field-core's references and their manifest (B-47).
            implementation(wip.kotlinx.serialization.json)
        }
    }
}

// The screens are compared with field-core's references: a change to them reruns the tests.
tasks.named("desktopTest") {
    inputs
        .dir(rootProject.layout.projectDirectory.dir("field-core/src/desktopTest/snapshots/design"))
        .withPropertyName("designReferences")
        .withPathSensitivity(PathSensitivity.RELATIVE)
    // The CI's allowance per screen (B-119).
    inputs
        .dir(rootProject.layout.projectDirectory.dir("field-core/src/desktopTest/snapshots/host"))
        .withPropertyName("hostAllowance")
        .withPathSensitivity(PathSensitivity.RELATIVE)
}

compose.desktop.application {
    mainClass = "io.github.youndie.field.sample.MainKt"
    nativeDistributions { packageName = "field-ui" }
}
