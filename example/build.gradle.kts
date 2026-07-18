plugins {
    alias(libs.plugins.loom)
}

base {
    archivesName.set("shaderlink-example")
}

dependencies {
    minecraft(libs.minecraft)

    implementation(libs.fabric.loader)
    implementation(libs.fabric.api)
    implementation(project(":fabric"))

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
