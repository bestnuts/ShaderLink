plugins {
    id("net.fabricmc.fabric-loom")
    `maven-publish`
}

val minecraftVersion = providers.gradleProperty("minecraft26Version").orElse("26.1.2").get()
val fabricApiVersion = requireNotNull(mapOf(
    "26.1" to "0.145.1+26.1",
    "26.1.1" to "0.145.4+26.1.1",
    "26.1.2" to "0.155.2+26.1.2"
)[minecraftVersion]) { "Unsupported Minecraft 26.1 version: $minecraftVersion" }

version = "${rootProject.version}+mc$minecraftVersion"
base { archivesName.set("shaderlink") }

sourceSets {
    main {
        java.srcDir("../fabric-26.2/src/main/java")
        java.exclude(
            "me/bestnuts/shaderlink/fabric/ShaderLinkFabricClient.java",
            "me/bestnuts/shaderlink/fabric/compat/GeometryDepthSources.java",
            "me/bestnuts/shaderlink/fabric/compat/IrisGeometryDepthSource.java",
            "me/bestnuts/shaderlink/fabric/mixin/**",
            "me/bestnuts/shaderlink/fabric/binding/MinecraftGeometryUniformBindings.java",
            "me/bestnuts/shaderlink/fabric/binding/ShaderLinkGeometryUniformBridge.java",
            "me/bestnuts/shaderlink/fabric/render/Block*.java",
            "me/bestnuts/shaderlink/fabric/render/Entity*.java",
            "me/bestnuts/shaderlink/fabric/render/Geometry*.java",
            "me/bestnuts/shaderlink/fabric/render/Gui*.java",
            "me/bestnuts/shaderlink/fabric/render/Item*.java",
            "me/bestnuts/shaderlink/fabric/render/Line*.java",
            "me/bestnuts/shaderlink/fabric/render/Map*.java",
            "me/bestnuts/shaderlink/fabric/render/Particle*.java",
            "me/bestnuts/shaderlink/fabric/render/PostComposite*.java",
            "me/bestnuts/shaderlink/fabric/render/Text*.java",
            "me/bestnuts/shaderlink/fabric/render/FabricLevelRenderAdapter.java",
            "me/bestnuts/shaderlink/fabric/render/AdaptiveFullscreenPassDevice.java",
            "me/bestnuts/shaderlink/fabric/render/FullscreenPipelineExecutor.java",
            "me/bestnuts/shaderlink/fabric/render/ImmediateEntityModelSubmission.java",
            "me/bestnuts/shaderlink/fabric/render/IntermediateRenderTargetPool.java",
            "me/bestnuts/shaderlink/fabric/render/IntermediateTargetFactory.java",
            "me/bestnuts/shaderlink/fabric/render/IntermediateTargets.java",
            "me/bestnuts/shaderlink/fabric/render/MinecraftBlockPassDevice.java",
            "me/bestnuts/shaderlink/fabric/render/MinecraftFullscreenPassDevice.java",
            "me/bestnuts/shaderlink/fabric/render/OpenGlGeometryReplayDevice.java",
            "me/bestnuts/shaderlink/fabric/render/OpenGlPostComposite*.java",
            "me/bestnuts/shaderlink/fabric/render/OpenGlRenderState.java",
            "me/bestnuts/shaderlink/fabric/render/OpenGlRuntimeBindings.java",
            "me/bestnuts/shaderlink/fabric/render/OpenGlRuntimeProgram.java",
            "me/bestnuts/shaderlink/fabric/render/OpenGlRuntimeProgramCache.java",
            "me/bestnuts/shaderlink/fabric/render/OpenGlVertexFormat.java",
            "me/bestnuts/shaderlink/fabric/render/PipelineFrameRenderer.java",
            "me/bestnuts/shaderlink/fabric/render/RenderPassExecutorRegistry.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkBlockRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkEntityRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkGuiRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkItemRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkLineRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkMapRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkParticleRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkTextRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/resource/PipelineResources.java",
            "me/bestnuts/shaderlink/fabric/shader/*ShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/MinecraftColorTargetStateFactory.java",
            "me/bestnuts/shaderlink/fabric/shader/MinecraftDepthStencilStateFactory.java",
            "me/bestnuts/shaderlink/fabric/shader/MinecraftRenderBackend.java"
        )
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
}

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("minecraft_version", minecraftVersion)
    filesMatching("fabric.mod.json") {
        expand("version" to project.version, "minecraft_version" to minecraftVersion)
    }
    from("../fabric-26.2/src/main/resources/assets") { into("assets") }
}

val patchVersions = listOf("26.1", "26.1.1", "26.1.2")
val patchBuilds = patchVersions.map { version ->
    tasks.register<Exec>("buildMinecraft${version.filter(Char::isDigit)}") {
        group = "build"
        description = "Builds ShaderLink for Minecraft $version"
        workingDir = rootDir
        commandLine("cmd", "/c", rootDir.resolve("gradlew.bat").absolutePath, ":fabric-26.1:build", "-Pminecraft26Version=$version")
    }
}

patchBuilds.zipWithNext().forEach { (previous, next) -> next.configure { mustRunAfter(previous) } }

tasks.register("buildAllPatches") {
    group = "build"
    description = "Builds ShaderLink for every Minecraft 26.1 patch"
    dependsOn(patchBuilds)
    mustRunAfter(":fabric-1.21.11:build", ":fabric-26.2:build", ":fabric-26.3:build")
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") { from(components["java"]) }
    }
}
