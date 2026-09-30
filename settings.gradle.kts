pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        mavenCentral()
        gradlePluginPortal()
    }
    resolutionStrategy.eachPlugin {
        if (requested.id.id.startsWith("net.fabricmc.fabric-loom")) useVersion("1.17.17")
    }
}

rootProject.name = "ShaderLink"
include("api")
include("common")
include("fabric-1.21.11")
include("fabric-26.1")
include("fabric-26.2")
include("fabric-26.3")
include("example")
project(":fabric-26.3").projectDir = file("fabric")
