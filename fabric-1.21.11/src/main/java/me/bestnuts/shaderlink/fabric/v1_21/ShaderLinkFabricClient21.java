package me.bestnuts.shaderlink.fabric.v1_21;

import me.bestnuts.shaderlink.api.ShaderRuntime;
import me.bestnuts.shaderlink.api.ShaderRuntimeInitializer;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.common.render.RenderSchedulerImpl;
import me.bestnuts.shaderlink.common.runtime.ShaderRuntimeImpl;
import me.bestnuts.shaderlink.common.uniform.UniformRegistryImpl;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferResolver21;
import me.bestnuts.shaderlink.fabric.binding.MinecraftGeometryUniformBindings;
import me.bestnuts.shaderlink.fabric.binding.ShaderLinkGeometryUniformBridge;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackStates;
import me.bestnuts.shaderlink.fabric.render.LegacyEntityBridge21;
import me.bestnuts.shaderlink.fabric.render.LegacyEntityPipeline21;
import me.bestnuts.shaderlink.fabric.render.LegacyItemBridge21;
import me.bestnuts.shaderlink.fabric.render.LegacyItemPipeline21;
import me.bestnuts.shaderlink.fabric.render.LegacyChunkBridge21;
import me.bestnuts.shaderlink.fabric.render.LegacyChunkPipeline21;
import me.bestnuts.shaderlink.fabric.render.LegacyLineBridge21;
import me.bestnuts.shaderlink.fabric.render.LegacyLinePipeline21;
import me.bestnuts.shaderlink.fabric.render.LegacyMapBridge21;
import me.bestnuts.shaderlink.fabric.render.LegacyMapPipeline21;
import me.bestnuts.shaderlink.fabric.render.PipelineFrameRenderer26;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkRenderBridge26;
import me.bestnuts.shaderlink.fabric.resource.PipelineResources21;
import me.bestnuts.shaderlink.fabric.uniform.ShaderLinkDefaultUniforms;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientLevel;

public final class ShaderLinkFabricClient21 implements ClientModInitializer {

    private final PipelineRegistryImpl pipelineRegistry = new PipelineRegistryImpl();
    private final PreparedPipelineRegistry preparedPipelineRegistry = new PreparedPipelineRegistry();
    private final CompiledPipelineRegistry compiledPipelineRegistry = new CompiledPipelineRegistry();
    private final UniformRegistryImpl uniformRegistry = new UniformRegistryImpl();
    private final MinecraftUniformBufferManager uniformBuffers = new MinecraftUniformBufferManager(uniformRegistry, new MinecraftUniformBufferResolver21());
    private final MinecraftGeometryUniformBindings geometryUniforms = new MinecraftGeometryUniformBindings(uniformBuffers);
    private final ShaderPackState shaderPackState = ShaderPackStates.detect();
    private final LegacyEntityPipeline21 entityRenderer = new LegacyEntityPipeline21(compiledPipelineRegistry);
    private final LegacyItemPipeline21 itemRenderer = new LegacyItemPipeline21(compiledPipelineRegistry, shaderPackState);
    private final LegacyChunkPipeline21 blockRenderer = new LegacyChunkPipeline21(compiledPipelineRegistry);
    private final LegacyLinePipeline21 lineRenderer = new LegacyLinePipeline21(compiledPipelineRegistry);
    private final LegacyMapPipeline21 mapRenderer = new LegacyMapPipeline21(compiledPipelineRegistry, shaderPackState);
    private final PipelineFrameRenderer26 frameRenderer = new PipelineFrameRenderer26(compiledPipelineRegistry, uniformBuffers);
    private final ShaderRuntime runtime = new ShaderRuntimeImpl(pipelineRegistry, uniformRegistry, new RenderSchedulerImpl());

    @Override
    public void onInitializeClient() {
        ShaderLinkDefaultUniforms.register(uniformRegistry, ClientLevel::getDayTime);
        FabricLoader.getInstance().getEntrypoints("shaderlink", ShaderRuntimeInitializer.class)
                .forEach(initializer -> initializer.initialize(runtime));
        ShaderLinkRenderBridge26.install(frameRenderer);
        ShaderLinkGeometryUniformBridge.install(geometryUniforms);
        LegacyEntityBridge21.install(entityRenderer);
        LegacyItemBridge21.install(itemRenderer);
        LegacyChunkBridge21.install(blockRenderer);
        LegacyLineBridge21.install(lineRenderer);
        LegacyMapBridge21.install(mapRenderer);
        PipelineResources21.register(pipelineRegistry, preparedPipelineRegistry, compiledPipelineRegistry, geometryUniforms, this::refresh);
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> close());
    }

    private void close() {
        LegacyEntityBridge21.uninstall(entityRenderer);
        LegacyItemBridge21.uninstall(itemRenderer);
        LegacyChunkBridge21.uninstall(blockRenderer);
        LegacyLineBridge21.uninstall(lineRenderer);
        LegacyMapBridge21.uninstall(mapRenderer);
        ShaderLinkGeometryUniformBridge.uninstall(geometryUniforms);
        ShaderLinkRenderBridge26.uninstall(frameRenderer);
        compiledPipelineRegistry.close();
        frameRenderer.close();
    }

    private void refresh() {
        entityRenderer.refresh();
        itemRenderer.refresh();
        blockRenderer.refresh();
        lineRenderer.refresh();
        mapRenderer.refresh();
    }
}
