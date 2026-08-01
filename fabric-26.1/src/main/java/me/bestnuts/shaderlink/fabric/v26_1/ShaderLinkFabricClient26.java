package me.bestnuts.shaderlink.fabric.v26_1;

import me.bestnuts.shaderlink.api.ShaderRuntime;
import me.bestnuts.shaderlink.api.ShaderRuntimeInitializer;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.common.render.RenderSchedulerImpl;
import me.bestnuts.shaderlink.common.runtime.ShaderRuntimeImpl;
import me.bestnuts.shaderlink.common.uniform.UniformRegistryImpl;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.render.FabricLevelRenderAdapter26;
import me.bestnuts.shaderlink.fabric.render.PipelineFrameRenderer26;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkRenderBridge26;
import me.bestnuts.shaderlink.fabric.resource.PipelineResources26;
import me.bestnuts.shaderlink.fabric.uniform.ShaderLinkDefaultUniforms;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientLevel;

public final class ShaderLinkFabricClient26 implements ClientModInitializer {

    private final PipelineRegistryImpl pipelineRegistry = new PipelineRegistryImpl();
    private final PreparedPipelineRegistry preparedPipelineRegistry = new PreparedPipelineRegistry();
    private final CompiledPipelineRegistry compiledPipelineRegistry = new CompiledPipelineRegistry();
    private final UniformRegistryImpl uniformRegistry = new UniformRegistryImpl();
    private final MinecraftUniformBufferManager uniformBuffers = new MinecraftUniformBufferManager(uniformRegistry);
    private final PipelineFrameRenderer26 frameRenderer = new PipelineFrameRenderer26(compiledPipelineRegistry, uniformBuffers);
    private final ShaderRuntime runtime = new ShaderRuntimeImpl(pipelineRegistry, uniformRegistry, new RenderSchedulerImpl());

    @Override
    public void onInitializeClient() {
        ShaderLinkDefaultUniforms.register(uniformRegistry, ClientLevel::getOverworldClockTime);
        FabricLoader.getInstance().getEntrypoints("shaderlink", ShaderRuntimeInitializer.class)
                .forEach(initializer -> initializer.initialize(runtime));
        ShaderLinkRenderBridge26.install(frameRenderer);
        FabricLevelRenderAdapter26.register();
        PipelineResources26.register(pipelineRegistry, preparedPipelineRegistry, compiledPipelineRegistry, () -> {
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> close());
    }

    private void close() {
        ShaderLinkRenderBridge26.uninstall(frameRenderer);
        compiledPipelineRegistry.close();
        frameRenderer.close();
    }
}
