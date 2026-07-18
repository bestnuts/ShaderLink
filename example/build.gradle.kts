plugins {
    alias(libs.plugins.loom)
}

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

base {
    archivesName.set("shaderlink-example")
}

dependencies {
    minecraft(libs.minecraft)

    implementation(libs.fabric.loader)
    implementation(libs.fabric.api)
    implementation(project(":fabric"))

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

    filesMatching("fabric.mod.json") {
        expand("version" to currentVersion)
    }
}
