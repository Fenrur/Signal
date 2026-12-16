plugins {
    kotlin("multiplatform") version "2.1.20"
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
