import org.jetbrains.dokka.gradle.engine.parameters.VisibilityModifier
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile

val ktlintEngineDependency = libs.ktlint.engine.get()
val ktlintEngineVersion = ktlintEngineDependency.version

plugins {
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.ktlint)
    alias(libs.plugins.detekt)
    alias(libs.plugins.dokka)
    application
    jacoco
}

group = "heimdall"
version = "0.1.0-SNAPSHOT"

val stdioJacocoAgent = configurations.create("stdioJacocoAgent")
val stdioProcessCoverageData = layout.buildDirectory.file("jacoco/stdio-process.exec")
val clearStdioProcessCoverageData =
    tasks.register<Delete>("clearStdioProcessCoverageData") {
        delete(stdioProcessCoverageData)
    }

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

kotlin {
    jvmToolchain(25)
}

application {
    mainClass.set("heimdall.bootstrap.HeimdallServerMain")
    applicationDefaultJvmArgs =
        listOf(
            "-Dheimdall.version=$version",
            "-Dkotlin-logging.logStartupMessage=false",
        )
}

tasks.named<Sync>("installDist") {
    providers.gradleProperty("heimdallInstallDirectory").orNull?.let { installDirectory ->
        destinationDirectory.set(file(installDirectory))
    }
}

tasks.withType<KotlinCompile>().configureEach {
    compilerOptions {
        allWarningsAsErrors.set(true)
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_25)
        freeCompilerArgs.add("-Xjdk-release=25")
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.withType<AbstractArchiveTask>().configureEach {
    isPreserveFileTimestamps = false
    isReproducibleFileOrder = true
}

dependencies {
    implementation(libs.mcp.kotlin.sdk.server)
    detektPlugins(
        files(
            "buildSrc/build/classes/kotlin/main",
            "buildSrc/build/resources/main",
        ),
    )
    add(stdioJacocoAgent.name, "org.jacoco:org.jacoco.agent:${libs.versions.jacoco.get()}:runtime")
    testImplementation(libs.archunit)
    testImplementation(libs.konsist)
    testImplementation(libs.kotlin.test)
    testImplementation(libs.kotlin.test.junit5)
    testRuntimeOnly(libs.junit.jupiter.engine)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    dependsOn(tasks.installDist, clearStdioProcessCoverageData)
    outputs.file(stdioProcessCoverageData)
    systemProperty("heimdall.jacocoAgent", stdioJacocoAgent.singleFile.absolutePath)
    systemProperty("heimdall.jacocoDestination", stdioProcessCoverageData.get().asFile.absolutePath)
    useJUnitPlatform()
    testLogging {
        events("failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        showExceptions = true
        showCauses = true
        showStackTraces = true
    }
    finalizedBy(tasks.jacocoTestReport)
}

val architectureTest =
    tasks.register<Test>("architectureTest") {
        description = "Verifies compiled component dependencies and Kotlin source structure."
        group = "verification"
        dependsOn(tasks.testClasses)
        testClassesDirs =
            sourceSets.test
                .get()
                .output.classesDirs
        classpath = sourceSets.test.get().runtimeClasspath
        useJUnitPlatform()
        include("**/heimdall/architecture/**/*Test.class")
        systemProperty(
            "heimdall.mainClassDirs",
            sourceSets.main
                .get()
                .output.classesDirs.asPath,
        )
        inputs.files(fileTree("src/main/kotlin") { include("**/*.kt") })
        inputs.files(fileTree("src/test/kotlin/heimdall/architecture") { include("**/*.kt") })
        inputs.file(layout.projectDirectory.file("docs/architecture/architecture.puml"))
    }

sourceSets.test {
    resources.srcDir("docs/architecture")
}

tasks.test {
    exclude("**/heimdall/architecture/**/*Test.class")
}

ktlint {
    version.set(ktlintEngineVersion)
    outputToConsole.set(true)
    coloredOutput.set(true)
    reporters {
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.PLAIN)
        reporter(org.jlleitschuh.gradle.ktlint.reporter.ReporterType.CHECKSTYLE)
    }
}

detekt {
    toolVersion.set(libs.versions.detekt.get())
    source.setFrom(files("src/main/kotlin", "src/test/kotlin"))
    config.setFrom(files("config/detekt/detekt.yml"))
    buildUponDefaultConfig.set(true)
    parallel.set(true)
}

tasks.withType<dev.detekt.gradle.Detekt>().configureEach {
    reports {
        html.required.set(true)
        sarif.required.set(true)
    }
    jvmTarget.set("25")
    libraries.setFrom(
        configurations.testRuntimeClasspath,
        sourceSets.main.get().output,
        sourceSets.test.get().output,
    )
}

dokka {
    moduleName.set("heimdall")
    dokkaPublications.html {
        moduleName.set("heimdall")
        outputDirectory.set(layout.buildDirectory.dir("dokka/html"))
        failOnWarning.set(true)
    }
    dokkaSourceSets.configureEach {
        if (name == "test") suppress.set(false)
        documentedVisibilities.set(
            setOf(
                VisibilityModifier.Public,
                VisibilityModifier.Protected,
                VisibilityModifier.Internal,
                VisibilityModifier.Private,
                VisibilityModifier.Package,
            ),
        )
        // Detekt owns missing API documentation checks. Dokka generates the docs without
        // applying a broader visibility-based undocumented warning policy.
        reportUndocumented.set(false)
    }
}

jacoco {
    toolVersion = libs.versions.jacoco.get()
}

val minimumLineCoverage = 0.90
val minimumBranchCoverage = 0.80

tasks.jacocoTestReport {
    dependsOn(tasks.test)
    executionData(stdioProcessCoverageData)
    reports {
        xml.required.set(true)
        html.required.set(true)
        csv.required.set(false)
    }
    val mainSourceSet = sourceSets.named("main").get()
    val mainClasses = mainSourceSet.output.classesDirs
    classDirectories.setFrom(mainClasses)
}

tasks.jacocoTestCoverageVerification {
    dependsOn(tasks.test)
    executionData(stdioProcessCoverageData)
    violationRules {
        rule {
            element = "BUNDLE"
            limit {
                counter = "LINE"
                value = "COVEREDRATIO"
                minimum = minimumLineCoverage.toBigDecimal()
            }
            limit {
                counter = "BRANCH"
                value = "COVEREDRATIO"
                minimum = minimumBranchCoverage.toBigDecimal()
            }
        }
    }
}

tasks.check {
    dependsOn(tasks.dokkaGenerate)
    dependsOn(tasks.jacocoTestCoverageVerification)
    dependsOn(architectureTest)
}
