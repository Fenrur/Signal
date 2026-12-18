import java.io.ByteArrayOutputStream
import org.gradle.plugins.signing.Sign
import org.jetbrains.kotlin.gradle.dsl.JvmTarget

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

apiValidation {
    @OptIn(kotlinx.validation.ExperimentalBCVApi::class)
    klib {
        enabled = true
        // The macOS CI job can compile every KLib, including the Apple targets.
        strictValidation = providers.gradleProperty("strictKlibValidation").orNull.toBoolean()
    }
}

kotlin {
    applyDefaultHierarchyTemplate()

    // ============ TARGETS ============

    jvmToolchain(17)
    jvm {
        compilerOptions {
            jvmTarget.set(JvmTarget.JVM_17)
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

val clientClasspath = files(tasks.named("jvmJar"), configurations.named("jvmCompileClasspath"))
val checkBindingTypes by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Check that Kotlin rejects unsafe mutable bindings."
    val fixture = file("src/compileTest/Bindings.kt")
    val output = layout.buildDirectory.dir("compileTest/bindings")
    inputs.file(fixture)
    inputs.files(clientClasspath)
    classpath = bindingCompiler
    mainClass.set("org.jetbrains.kotlin.cli.jvm.K2JVMCompiler")
    val diagnostics = ByteArrayOutputStream()
    errorOutput = diagnostics
    isIgnoreExitValue = true
    doFirst {
        args("-no-stdlib", "-no-reflect", "-jvm-target", "17", "-Xrender-internal-diagnostic-names",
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

val catalogue = file("OPERATORS.md")
val catalogueSample = layout.buildDirectory.file("compileTest/Catalogue.kt")
val checkOperatorCatalogue by tasks.registering {
    group = "verification"
    description = "Check every operator source, test link and count, and extract the published sample."
    val declarations = fileTree("src") { include("commonMain/**/operators/*.kt", "jvmMain/**/operators/*.kt") }
    val tests = fileTree("src") { include("commonTest/**/operators/*.kt", "jvmTest/**/operators/*.kt") }
    inputs.files(catalogue, declarations, tests)
    outputs.file(catalogueSample)
    doLast {
        val markdown = catalogue.readText()
        val family = Regex("""\| \[`[^`]+`\]\((src/[^)]+)\) \| (\d+) \| \[(\d+)\]\((src/[^)]+)\)""")
        val functions = Regex("""(?m)^\s*(?:(?:public|infix|operator|inline|suspend|tailrec) )*fun """)
        val listed = mutableSetOf<File>()
        for (match in family.findAll(markdown)) {
            val (source, signatures, cases, test) = match.destructured
            check(listed.add(file(source))) { "Duplicate catalogue entry for $source" }
            val expectedTest = source.replace("Main/", "Test/").removeSuffix(".kt") + "Test.kt"
            check(test == expectedTest) { "Expected the test link for $source to point to $expectedTest" }
            check(file(source) in declarations && functions.findAll(file(source).readText()).count() == signatures.toInt()) {
                "Check the link and signature count for $source"
            }
            check(file(test) in tests && Regex("""@Test\b""").findAll(file(test).readText()).count() == cases.toInt()) {
                "Check the link and test count for $test"
            }
        }
        check(listed == declarations.files) { "Missing entries in OPERATORS.md: ${declarations.files - listed}" }
        val example = markdown.substringAfter("```kotlin\n").substringBefore("\n```")
        catalogueSample.get().asFile.writeText("package catalogue\n\n$example")
    }
}

val clientOutput = layout.buildDirectory.dir("compileTest/client")
val compileSignalClient by tasks.registering(JavaExec::class) {
    val fixture = file("src/compileTest/Client.kt")
    dependsOn(checkOperatorCatalogue)
    inputs.files(fixture, catalogueSample, clientClasspath)
    outputs.dir(clientOutput)
    classpath = bindingCompiler
    mainClass.set("org.jetbrains.kotlin.cli.jvm.K2JVMCompiler")
    doFirst {
        args("-no-stdlib", "-no-reflect", "-jvm-target", "17", "-classpath", clientClasspath.asPath,
            "-d", clientOutput.get().asFile, fixture, catalogueSample.get().asFile)
    }
}

val checkSignalClient by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Compile and run the external Kotlin/JVM 17 client and catalogue sample."
    val previousClient = providers.gradleProperty("previousClientDir")
    if (previousClient.isPresent) {
        // Run bytecode from a previous build, including inlined batch calls.
        classpath = files(previousClient.get(), clientClasspath)
    } else {
        dependsOn(compileSignalClient)
        classpath = files(clientOutput, clientClasspath)
    }
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
    mainClass.set("consumer.ClientKt")
}

val javaClientClasspath = files(tasks.named("jvmJar"), configurations.named("jvmRuntimeClasspath"))
val compileJavaClient by tasks.registering(JavaCompile::class) {
    source("src/compileTest/JavaClient.java")
    classpath = javaClientClasspath
    destinationDirectory.set(layout.buildDirectory.dir("compileTest/java"))
    javaCompiler.set(javaToolchains.compilerFor { languageVersion.set(JavaLanguageVersion.of(17)) })
}

val checkJavaClient by tasks.registering(JavaExec::class) {
    group = "verification"
    description = "Run a Java consumer without optional compile-only dependencies."
    classpath = files(compileJavaClient, javaClientClasspath)
    javaLauncher.set(javaToolchains.launcherFor { languageVersion.set(JavaLanguageVersion.of(17)) })
    mainClass.set("consumer.JavaClient")
}

tasks.named("check") { dependsOn(checkBindingTypes, checkSignalClient, checkJavaClient) }

val checkReleaseVersion by tasks.registering {
    group = "verification"
    description = "Require the release tag and Maven coordinates to match before signing."
    val tag = providers.environmentVariable("GITHUB_REF_NAME")
    val ref = providers.environmentVariable("GITHUB_REF")
    val release = providers.environmentVariable("RELEASE_TAG")
    val expected = project.version.toString()
    doLast {
        val name = tag.orNull
        check(expected.matches(Regex("""\d+\.\d+\.\d+""")) &&
            name?.removePrefix("v") == expected && ref.orNull == "refs/tags/$name" &&
            release.orElse(tag).orNull == name
        ) { "Expected GitHub release and tag $expected or v$expected for the configured Maven version" }
    }
}

if (providers.environmentVariable("GITHUB_EVENT_NAME").orNull == "release") {
    tasks.withType<Sign>().configureEach { dependsOn(checkReleaseVersion) }
}

// The release builder has no credentials. It can only stage the publications
// locally. A separate runner verifies and signs these files without Gradle.
val stageRelease = providers.gradleProperty("stageRelease").orNull.toBoolean()
if (stageRelease) {
    publishing.repositories.maven {
        name = "staging"
        url = layout.buildDirectory.dir("staging").get().asFile.toURI()
    }
    tasks.withType<PublishToMavenRepository>().configureEach { dependsOn(checkReleaseVersion) }
}

mavenPublishing {
    if (!stageRelease) {
        publishToMavenCentral()
        signAllPublications()
    }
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
