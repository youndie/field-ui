// The library: everything a consumer of field-ui depends on (research D1). One module; the engine port
// lives in `io.github.youndie.field.engine` and imports nothing from Compose, so a split stays a move.
// No Material artefact, no sample and no design references here.
plugins {
    alias(wip.plugins.kotlinMultiplatform)
    alias(wip.plugins.composeMultiplatform)
    alias(wip.plugins.composeCompiler)
    alias(wip.plugins.androidKotlinMultiplatformLibrary)
    id("io.github.youndie.sborka.kmp")
    id("io.github.youndie.sborka.lint")
    // Mutation testing (kaputt, through sborka): nothing is instrumented until `mutationTest` is named;
    // then the lines changed since origin/main are.
    id("io.github.youndie.sborka.mutation")
    // Every push to `main` publishes `<version>.<run>` to the Reposilite (B-54).
    id("io.github.youndie.sborka.publish")
}

// Desktop, Android, iOS and wasm. Desktop is where the screenshot and parity gate runs, so a green
// `check` says nothing visual about the other three (research D7).
kotlin {
    jvm("desktop")

    // The public API is pinned: `field-core/api/` is the committed dump, and `check` fails on any
    // change to it that was not recorded with `updateKotlinAbi`.
    @OptIn(org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation::class)
    abiValidation {}

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        // Required by the Compose plugin's own check (CMP-4906): without an executable binary the
        // Skiko runtime cannot be bundled for the target's tests, and `build` fails on it.
        binaries.executable()
    }

    iosArm64()
    iosSimulatorArm64()

    android {
        // Off by default in AGP's KMP plugin, and with it off the AAR ships without the bundled
        // fonts B-02 adds, green (kvadrant-ui B-37).
        androidResources { enable = true }

        namespace = "io.github.youndie.field"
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

    // `foundation` and nothing above it (research D1).
    sourceSets {
        commonMain.dependencies {
            implementation(wip.compose.runtime)
            implementation(wip.compose.foundation)
            implementation(wip.compose.ui)
            // The bundled fonts (B-02). Not in `wip`, and the plugin's accessor is the one place its
            // version follows the Compose plugin's own (toon-ui, plakat-ui and mutant-ui do the same).
            implementation(compose.components.resources)
        }
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
        getByName("desktopTest").dependencies {
            // The host's skia. Never in a published source set: the POM would pin the machine
            // that published.
            implementation(compose.desktop.currentOs)
            implementation(wip.compose.ui.test)
            // The parity helper reads the references' manifest (B-04).
            implementation(wip.kotlinx.serialization.json)
        }
    }
}

compose.resources {
    packageOfResClass = "io.github.youndie.field.resources"
}

// A test that reads files outside the compiled classpath declares them, or Gradle leaves it
// UP-TO-DATE over a change and reports the last run's verdict. The engine-boundary test reads the
// engine's sources; later tests read the vendored design.
tasks.withType<Test>().configureEach {
    inputs
        .dir(layout.projectDirectory.dir("src/commonMain/kotlin/io/github/youndie/field/engine"))
        .withPropertyName("engineSources")
        .withPathSensitivity(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    // The floor test (B-04) and later parity read the Chrome references.
    inputs
        .dir(layout.projectDirectory.dir("src/desktopTest/snapshots"))
        .withPropertyName("designReferences")
        .withPathSensitivity(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    // The font tests read the bundled files straight from the resources directory.
    inputs
        .dir(layout.projectDirectory.dir("src/commonMain/composeResources/font"))
        .withPropertyName("fonts")
        .withPathSensitivity(org.gradle.api.tasks.PathSensitivity.RELATIVE)
    inputs
        .dir(rootProject.layout.projectDirectory.dir("reference/design-system"))
        .withPropertyName("designSystem")
        .withPathSensitivity(org.gradle.api.tasks.PathSensitivity.RELATIVE)
}

// The shared iOS metadata compilation, and only it, without warnings-as-errors. CMP 1.12's own graph
// puts two lifecycle klibs with one `unique_name` on it, and the KLIB loader's warning about that is
// not something this module can fix (toon-ui, oldge-ui, plakat-ui and mutant-ui made the same cut). The
// per-target iOS compilations keep -Werror, so a warning in this library's own code still fails.
tasks
    .matching {
        it.name in
            setOf("compileIosMainKotlinMetadata", "compileAppleMainKotlinMetadata", "compileNativeMainKotlinMetadata")
    }.configureEach {
        (this as org.jetbrains.kotlin.gradle.tasks.KotlinCompilationTask<*>).compilerOptions.allWarningsAsErrors.set(
            false,
        )
    }

// mutant-ui B-71: a test task is never taken from the build cache. Under `allTests` and `check`, Kotlin
// lets a test task with failing tests succeed and fails the aggregate after it, so the failed run is
// stored like any other; a fresh checkout then loads it and the build passes without a test having run.
tasks.withType<AbstractTestTask>().configureEach {
    outputs.cacheIf("a cached test run replays its failures as a pass (mutant-ui B-71)") { false }
}

// B-05: the frame's cost on the desktop JVM, in a real window on top for about a minute; not part of check.
// `./gradlew :field-core:frameBench --args="$(git rev-parse --short HEAD)" > logs/b-05/<date>-desktop.log`
tasks.register<JavaExec>("frameBench") {
    group = "verification"
    description = "Measures the field's compute and draw per frame in a real window; not part of check."
    mainClass = "io.github.youndie.field.bench.FrameBenchKt"
    val test =
        kotlin.targets
            .getByName("desktop")
            .compilations
            .getByName("test")
    classpath = test.output.allOutputs + test.runtimeDependencyFiles!!
    dependsOn(test.compileAllTaskName)
    notCompatibleWithConfigurationCache("a measurement, run by hand")
}
