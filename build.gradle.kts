plugins {
    base
}

val modVersion = libs.versions.mod.get()

allprojects {
    version = modVersion
    group = "me.bestnuts"
}

subprojects {
    tasks.withType<JavaCompile>().configureEach {
        options.release.set(if (project.name.startsWith("fabric-26") || project.name == "example") 25 else 21)
    }

    plugins.withId("java") {
        extensions.configure<JavaPluginExtension> {
            toolchain.languageVersion.set(JavaLanguageVersion.of(25))
            withSourcesJar()
        }
    }
}

tasks.register("buildSupportedVersions") {
    group = "build"
    description = "Builds every supported Minecraft version"
    dependsOn(":fabric-1.21.11:build", ":fabric-26.1:buildAllPatches", ":fabric-26.2:build", ":fabric-26.3:build")
}

tasks.named("build") {
    dependsOn(":api:build", ":common:build", ":fabric-26.3:build")
}
