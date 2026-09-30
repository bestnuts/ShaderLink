plugins {
    id("net.fabricmc.fabric-loom-remap")
    `maven-publish`
}

val minecraftVersion = "1.21.11"

version = "${rootProject.version}+mc$minecraftVersion"
base { archivesName.set("shaderlink") }

sourceSets {
    main {
        java.srcDir("../fabric-26.2/src/main/java")
        java.srcDir("../fabric-26.1/src/main/java")
        java.exclude(
            "me/bestnuts/shaderlink/fabric/ShaderLinkFabricClient.java",
            "me/bestnuts/shaderlink/fabric/compat/GeometryDepthSources.java",
            "me/bestnuts/shaderlink/fabric/compat/IrisGeometryDepthSource.java",
            "me/bestnuts/shaderlink/fabric/mixin/**",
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
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkGuiElementRenderState.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkItemRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkLineRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkMapRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkParticleRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/render/ShaderLinkTextRenderBridge.java",
            "me/bestnuts/shaderlink/fabric/resource/PipelineResources.java",
            "me/bestnuts/shaderlink/fabric/shader/BlockShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/EntityShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/GuiShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/GuiTexturedShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/ItemShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/LineShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/ParticleShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/TextShaderBindingPolicy.java",
            "me/bestnuts/shaderlink/fabric/shader/MinecraftColorTargetStateFactory.java",
            "me/bestnuts/shaderlink/fabric/shader/MinecraftDepthStencilStateFactory.java",
            "me/bestnuts/shaderlink/fabric/shader/MinecraftRenderBackend.java",
            "me/bestnuts/shaderlink/fabric/shader/MinecraftRenderBackend26.java",
            "me/bestnuts/shaderlink/fabric/resource/PipelineResources26.java",
            "me/bestnuts/shaderlink/fabric/resource/PipelineResourceReloadListener.java",
            "me/bestnuts/shaderlink/fabric/render/FabricLevelRenderAdapter26.java",
            "me/bestnuts/shaderlink/fabric/v26_1/ShaderLinkFabricClient26.java"
        )
    }
}

dependencies {
    minecraft("com.mojang:minecraft:$minecraftVersion")
    mappings(loom.officialMojangMappings())
    modImplementation(libs.fabric.loader)
    modImplementation("net.fabricmc.fabric-api:fabric-api:0.141.6+1.21.11")
    implementation(project(":api"))
    implementation(project(":common"))
    include(project(":api"))
    include(project(":common"))
}

tasks.processResources {
    inputs.property("version", project.version)
    filesMatching("fabric.mod.json") { expand("version" to project.version) }
    from("../fabric-26.2/src/main/resources/assets") { into("assets") }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") { from(components["java"]) }
    }
}
