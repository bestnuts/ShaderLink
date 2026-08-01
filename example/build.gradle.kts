plugins {
    id("net.fabricmc.fabric-loom")
}

val minecraftVersion = "26.2"
val fabricApiVersion = "0.156.0+26.2"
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

base { archivesName.set("shaderlink-example") }

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")

    implementation(libs.fabric.loader)
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")
    implementation(project(":fabric-26.2"))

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
