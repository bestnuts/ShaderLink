pluginManagement {
    repositories {
        maven("https://maven.fabricmc.net/")
        mavenCentral()
        gradlePluginPortal()
    }
}

rootProject.name = "ShaderLink"
include("api")
include("common")
include("fabric")
include("example")
