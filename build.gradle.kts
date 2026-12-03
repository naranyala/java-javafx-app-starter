plugins {
    application
    java
}

group = providers.gradleProperty("appGroup").getOrElse("com.example")
version = providers.gradleProperty("appVersion").getOrElse("0.1.0")

val appName = providers.gradleProperty("appName").getOrElse("JavaFX Starter")
val appPackageName = providers.gradleProperty("appPackageName").getOrElse("JavaFXStarter")
val appMainClass = providers.gradleProperty("appMainClass").getOrElse("com.example.app.Launcher")

repositories {
    mavenCentral()
}

val javafxVersion = "21.0.13"

/**
 * JavaFX ships native libraries per platform. Detect the build machine so the
 * correct classifier is pulled from Maven Central.
 *
 * Supported classifiers: linux, linux-aarch64, mac, mac-aarch64, win.
 */
val javafxPlatform: String = run {
    val os = System.getProperty("os.name").lowercase()
    val arch = System.getProperty("os.arch").lowercase()
    when {
        os.contains("win") && (arch == "amd64" || arch == "x86_64") -> "win"
        os.contains("mac") && (arch == "aarch64" || arch == "arm64") -> "mac-aarch64"
        os.contains("mac") && (arch == "x86_64" || arch == "amd64") -> "mac"
        os.contains("linux") && (arch == "aarch64" || arch == "arm64") -> "linux-aarch64"
        os.contains("linux") && (arch == "x86_64" || arch == "amd64") -> "linux"
        else -> throw GradleException("Unsupported JavaFX build platform: $os ($arch). Set up a supported OS/architecture or add its JavaFX classifier.")
    }
}

dependencies {
    implementation("org.slf4j:slf4j-api:2.0.17")
    runtimeOnly("ch.qos.logback:logback-classic:1.5.18")

    listOf("base", "graphics", "controls", "fxml").forEach { module ->
        implementation("org.openjfx:javafx-$module:$javafxVersion:$javafxPlatform")
    }

    testImplementation(platform("org.junit:junit-bom:5.14.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

application {
    // Launch through a plain class, not one extending Application: JavaFX
    // otherwise refuses to start when the runtime is on the classpath.
    mainClass = appMainClass
    applicationDefaultJvmArgs = listOf("-Dapp.name=$appName", "-Dapp.version=$version")
}

tasks.jar {
    // Fixed name keeps the jpackage task below simple.
    archiveFileName = "app.jar"
}

tasks.test {
    useJUnitPlatform()
}

/**
 * Builds a self-contained native app image with jpackage (bundled with JDK 21).
 * Output: build/jpackage/<name>
 *
 * Run: ./gradlew packageApp
 */
tasks.register<Exec>("packageApp") {
    group = "distribution"
    description = "Builds a native application image with jpackage."
    dependsOn(tasks.installDist)

    val installDir = layout.buildDirectory.dir("install/${rootProject.name}/lib").get().asFile
    val outputDir = layout.buildDirectory.dir("jpackage").get().asFile

    doFirst {
        outputDir.deleteRecursively()
        outputDir.mkdirs()
    }

    commandLine(
        "${System.getProperty("java.home")}/bin/jpackage",
        "--type", "app-image",
        "--name", appPackageName,
        "--app-version", project.version.toString(),
        "--java-options", "-Dapp.name=$appName",
        "--java-options", "-Dapp.version=${project.version}",
        "--input", installDir.absolutePath,
        "--main-jar", "app.jar",
        "--main-class", appMainClass,
        "--dest", outputDir.absolutePath,
    )
}
