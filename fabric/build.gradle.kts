plugins {
    alias(libs.plugins.loom)
    `maven-publish`
}

base {
    archivesName.set("shaderlink")
}

dependencies {
    minecraft(libs.minecraft)

    implementation(libs.fabric.loader)
    implementation(libs.fabric.api)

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

    filesMatching("fabric.mod.json") {
        expand("version" to currentVersion)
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
