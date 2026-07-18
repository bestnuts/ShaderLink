plugins {
    alias(libs.plugins.loom) apply false
    base
}

val modVersion = libs.versions.mod.get()

allprojects {
    version = modVersion
    group = "me.bestnuts"
}

subprojects {
    tasks.withType<JavaCompile>().configureEach {
        options.release.set(25)
    }

    plugins.withId("java") {
        extensions.configure<JavaPluginExtension> {
            toolchain.languageVersion.set(JavaLanguageVersion.of(25))
            withSourcesJar()
        }
    }
}

tasks.named("build") {
    dependsOn(":api:build", ":common:build", ":fabric:build")
}
