plugins {
    id("net.fabricmc.fabric-loom")
    `maven-publish`
}

val minecraftVersion = "26.3"
val fabricApiVersion = "0.161.0+26.3"
val requiredJavaVersion = 25

// The preprocessor tests run shaderc, which needs native libraries that Loom only provides to the game.
// The version must match the LWJGL that Minecraft 26.3 uses.
val lwjglVersion = "3.4.3"
val lwjglNatives = run {
    val os = System.getProperty("os.name").lowercase()
    val arm = System.getProperty("os.arch").let { it == "aarch64" || it == "arm64" }
    when {
        os.contains("win") -> if (arm) "natives-windows-arm64" else "natives-windows"
        os.contains("mac") -> if (arm) "natives-macos-arm64" else "natives-macos"
        else -> if (arm) "natives-linux-arm64" else "natives-linux"
    }
}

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
    testRuntimeOnly("org.lwjgl:lwjgl:$lwjglVersion:$lwjglNatives")
    testRuntimeOnly("org.lwjgl:lwjgl-shaderc:$lwjglVersion:$lwjglNatives")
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
