plugins {
    id("net.fabricmc.fabric-loom")
}

val minecraftVersion = "26.3"
val fabricApiVersion = "0.161.0+26.3"
val requiredJavaVersion = 25

version = "${rootProject.version}+mc$minecraftVersion"

repositories {
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven")
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
}

val compatibilityProfile = providers.gradleProperty("shaderlink.compat").orElse("vanilla").get()
require(compatibilityProfile in setOf("vanilla", "sodium", "iris")) {
    "shaderlink.compat must be vanilla, sodium, or iris"
}

// Graphics backend for runClient. Iris reads the backend from options.txt, not from this argument, so the
// iris profile also needs preferredGraphicsBackend set there.
val graphicsBackend = providers.gradleProperty("shaderlink.graphics").orNull
require(graphicsBackend == null || graphicsBackend in setOf("default", "opengl", "vulkan")) {
    "shaderlink.graphics must be default, opengl, or vulkan"
}

if (graphicsBackend != null) {
    tasks.named<JavaExec>("runClient") {
        args("--graphicsBackend", graphicsBackend)
    }
}

base { archivesName.set("shaderlink-example") }

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")

    implementation(libs.fabric.loader)
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
    implementation(project(":fabric-26.3"))

    if (compatibilityProfile == "sodium" || compatibilityProfile == "iris") {
        add("localRuntime", libs.sodium)
    }
    if (compatibilityProfile == "iris") {
        add("localRuntime", libs.iris)
    }

    testImplementation(project(":api"))
    testImplementation(project(":common"))
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
}

tasks.test {
    useJUnitPlatform()
}

tasks.processResources {
    val currentVersion = project.version.toString()
    inputs.property("version", currentVersion)
    inputs.property("minecraft_version", minecraftVersion)
    inputs.property("java_version", requiredJavaVersion)

    filesMatching("fabric.mod.json") {
        expand(
            "version" to currentVersion,
            "minecraft_version" to minecraftVersion,
            "java_version" to requiredJavaVersion
        )
    }
}
