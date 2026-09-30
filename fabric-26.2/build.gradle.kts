plugins {
    id("net.fabricmc.fabric-loom")
    `maven-publish`
}

val minecraftVersion = "26.2"
val fabricApiVersion = "0.156.0+26.2"
val requiredJavaVersion = 25

version = "${rootProject.version}+mc$minecraftVersion"
base { archivesName.set("shaderlink") }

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

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")

    implementation(libs.fabric.loader)
    implementation("net.fabricmc.fabric-api:fabric-api:$fabricApiVersion")

    implementation(project(":api"))
    implementation(project(":common"))
    include(project(":api"))
    include(project(":common"))

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.junit.platform.launcher)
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

tasks.test {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}
