import java.io.ByteArrayOutputStream

plugins {
    kotlin("multiplatform") version "2.1.20"
    id("org.jetbrains.kotlinx.binary-compatibility-validator") version "0.18.2"
    id("org.jetbrains.dokka") version "2.1.0"
    id("com.vanniktech.maven.publish") version "0.34.0"
}

group = "io.github.fenrur"
version = System.getenv("VERSION") ?: "4.0.0"

repositories {
    mavenCentral()
}

kotlin {
    applyDefaultHierarchyTemplate()

    // ============ TARGETS ============

    jvm {
        compilerOptions {
            freeCompilerArgs.add("-Xjsr305=strict")
        }
    }

    js {
        browser()
        nodejs()
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmJs {
        browser()
        nodejs()
    }

    @OptIn(org.jetbrains.kotlin.gradle.ExperimentalWasmDsl::class)
    wasmWasi {
        nodejs()
    }

    // Native targets
    linuxX64()
    macosX64()
    macosArm64()
    mingwX64()
    iosArm64()
    iosSimulatorArm64()

    // ============ COMPILER OPTIONS ============

    compilerOptions {
        optIn.add("kotlin.concurrent.atomics.ExperimentalAtomicApi")
        freeCompilerArgs.add("-Xexpect-actual-classes")
    }

    // ============ SOURCE SETS ============

    sourceSets {
        commonMain {
            dependencies {
                // Flow integration is part of the library and is published as a runtime dependency.
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.10.1")
            }
        }

        commonTest {
            dependencies {
                implementation(kotlin("test"))
                implementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.10.1")
            }
        }

        jvmMain {
            dependencies {
                // Reactive Streams is optional
                compileOnly("org.reactivestreams:reactive-streams:1.0.4")
            }
        }

        jvmTest {
            dependencies {
                implementation(kotlin("test-junit5"))
                implementation("org.reactivestreams:reactive-streams:1.0.4")
                implementation("org.reactivestreams:reactive-streams-tck:1.0.4")
            }
        }

        // Intermediate source set for single-threaded platforms (JS, WasmJS, WasmWASI)
        val singleThreadedMain by creating {
            dependsOn(commonMain.get())
        }

        jsMain {
            dependsOn(singleThreadedMain)
        }

        wasmJsMain {
            dependsOn(singleThreadedMain)
        }

        wasmWasiMain {
            dependsOn(singleThreadedMain)
        }

        // Intermediate test source set for multi-threaded platforms (JVM + Native)
        val multiThreadedTest by creating {
            dependsOn(commonTest.get())
        }

        jvmTest {
            dependsOn(multiThreadedTest)
        }

        nativeTest {
            dependsOn(multiThreadedTest)
        }
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
}

// Compile an external client against the published JVM surface. The fixture
// must fail only at the annotated calls, never due to missing dependencies.
val bindingCompiler by configurations.creating
dependencies {
    bindingCompiler("org.jetbrains.kotlin:kotlin-compiler-embeddable:2.1.20")
}

val checkBindingTypes by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Check that Kotlin rejects unsafe mutable bindings."
    val fixture = file("src/compileTest/Bindings.kt")
    val clientClasspath = files(tasks.named("jvmJar"), configurations.named("jvmCompileClasspath"))
    val output = layout.buildDirectory.dir("compileTest")
    inputs.file(fixture)
    inputs.files(clientClasspath)
    classpath = bindingCompiler
    mainClass.set("org.jetbrains.kotlin.cli.jvm.K2JVMCompiler")
    val diagnostics = ByteArrayOutputStream()
    errorOutput = diagnostics
    isIgnoreExitValue = true
    doFirst {
        args("-no-stdlib", "-no-reflect", "-Xrender-internal-diagnostic-names",
            "-classpath", clientClasspath.asPath, "-d", output.get().asFile, fixture)
    }
    doLast {
        val expected = fixture.readLines().mapIndexedNotNull { index, line ->
            if ("// error " in line) (index + 1) to line.substringAfter("// error ") else null
        }
        val log = diagnostics.toString()
        val errors = log.lineSequence().filter { "error:" in it }.toList()
        check(executionResult.get().exitValue == 1 && errors.size == expected.size &&
            expected.all { (line, id) -> errors.any { "Bindings.kt:$line:" in it && "[$id]" in it } }
        ) { "Unexpected Kotlin diagnostics for the binding contract\n$log" }
    }
}

tasks.named("check") { dependsOn(checkBindingTypes) }

mavenPublishing {
    publishToMavenCentral()
    signAllPublications()
    coordinates("io.github.fenrur", "signal", version.toString())

    pom {
        name = "Signal"
        description = "A reactive signal library for Kotlin Multiplatform"
        url = "https://github.com/fenrur/signal"
        inceptionYear = "2026"

        licenses {
            license {
                name = "MIT License"
                url = "https://opensource.org/licenses/MIT"
            }
        }

        developers {
            developer {
                id = "fenrur"
                name = "Livio TINNIRELLO"
            }
        }

        scm {
            url = "https://github.com/fenrur/signal"
            connection = "scm:git:git://github.com/fenrur/signal.git"
            developerConnection = "scm:git:ssh://github.com/fenrur/signal.git"
        }
    }
}
