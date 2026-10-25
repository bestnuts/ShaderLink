package me.bestnuts.shaderlink.fabric;

import me.bestnuts.shaderlink.api.ShaderRuntime;
import me.bestnuts.shaderlink.api.ShaderRuntimeInitializer;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.common.render.RenderSchedulerImpl;
import me.bestnuts.shaderlink.common.runtime.ShaderRuntimeImpl;
import me.bestnuts.shaderlink.common.uniform.UniformRegistryImpl;
import me.bestnuts.shaderlink.fabric.binding.MinecraftUniformBufferManager;
import me.bestnuts.shaderlink.fabric.binding.MinecraftGeometryUniformBindings;
import me.bestnuts.shaderlink.fabric.binding.ShaderLinkGeometryUniformBridge;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackStates;
import me.bestnuts.shaderlink.fabric.compat.ShaderPackState;
import me.bestnuts.shaderlink.fabric.compat.GeometryDepthSources;
import me.bestnuts.shaderlink.fabric.compat.GraphicsBackend;
import me.bestnuts.shaderlink.fabric.compat.IrisPipelineFixes;
import me.bestnuts.shaderlink.fabric.render.FabricLevelRenderAdapter;
import me.bestnuts.shaderlink.fabric.render.EntityPipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.BlockPipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.ItemPipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.ParticlePipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.GuiPipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.TextPipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.LinePipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.MapPipelineRenderer;
import me.bestnuts.shaderlink.fabric.render.FullscreenPipelineExecutor;
import me.bestnuts.shaderlink.fabric.render.PipelineFrameRenderer;
import me.bestnuts.shaderlink.fabric.render.RenderPassExecutorRegistry;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkEntityRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkBlockRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkItemRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkParticleRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkGuiRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkTextRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkLineRenderBridge;
import me.bestnuts.shaderlink.fabric.render.ShaderLinkMapRenderBridge;
import me.bestnuts.shaderlink.fabric.render.RenderCompatibilityDiagnostics;
import me.bestnuts.shaderlink.fabric.render.RenderPassExecutionPolicy;
import me.bestnuts.shaderlink.fabric.render.PostCompositeGeometryRenderer;
import me.bestnuts.shaderlink.fabric.resource.PipelineResources;
import me.bestnuts.shaderlink.fabric.uniform.ShaderLinkDefaultUniforms;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.multiplayer.ClientLevel;

public final class ShaderLinkFabricClient implements ClientModInitializer {

    private final ShaderPackState shaderPackState = ShaderPackStates.detect();
    private final RenderPassExecutionPolicy executionPolicy = new RenderPassExecutionPolicy(
            shaderPackState,
            FabricLoader.getInstance().isModLoaded("sodium")
                    || FabricLoader.getInstance().isModLoaded("iris"),
            GraphicsBackend::isOpenGl
    );
    private final PipelineRegistryImpl pipelineRegistry = new PipelineRegistryImpl();
    private final PreparedPipelineRegistry preparedPipelineRegistry = new PreparedPipelineRegistry();
    private final CompiledPipelineRegistry compiledPipelineRegistry = new CompiledPipelineRegistry();
    private final UniformRegistryImpl uniformRegistry = new UniformRegistryImpl();
    private final MinecraftUniformBufferManager uniformBufferManager = new MinecraftUniformBufferManager(
            uniformRegistry
    );
    private final MinecraftGeometryUniformBindings geometryUniformBindings =
            new MinecraftGeometryUniformBindings(uniformBufferManager);
    private final PostCompositeGeometryRenderer postCompositeGeometryRenderer =
            new PostCompositeGeometryRenderer(
                    uniformBufferManager,
                    GeometryDepthSources.detect(shaderPackState)
            );
    private final FullscreenPipelineExecutor pipelineExecutor = new FullscreenPipelineExecutor(
            uniformBufferManager,
            shaderPackState
    );
    private final RenderPassExecutorRegistry executorRegistry = RenderPassExecutorRegistry.withScreenSpacePasses(
            pipelineExecutor,
            executionPolicy
    );
    private final PipelineFrameRenderer frameRenderer = new PipelineFrameRenderer(
            compiledPipelineRegistry,
            executorRegistry,
            postCompositeGeometryRenderer
    );
    private final EntityPipelineRenderer entityRenderer = new EntityPipelineRenderer(
            compiledPipelineRegistry,
            executionPolicy,
            postCompositeGeometryRenderer
    );
    private final BlockPipelineRenderer blockRenderer = new BlockPipelineRenderer(
            compiledPipelineRegistry,
            executionPolicy
    );
    private final ItemPipelineRenderer itemRenderer = new ItemPipelineRenderer(
            compiledPipelineRegistry,
            executionPolicy,
            postCompositeGeometryRenderer
    );
    private final ParticlePipelineRenderer particleRenderer = new ParticlePipelineRenderer(
            compiledPipelineRegistry,
            executionPolicy,
            postCompositeGeometryRenderer
    );
    private final GuiPipelineRenderer guiRenderer = new GuiPipelineRenderer(compiledPipelineRegistry);
    private final TextPipelineRenderer textRenderer = new TextPipelineRenderer(compiledPipelineRegistry);
    private final LinePipelineRenderer lineRenderer = new LinePipelineRenderer(compiledPipelineRegistry, executionPolicy, postCompositeGeometryRenderer);
    private final MapPipelineRenderer mapRenderer = new MapPipelineRenderer(compiledPipelineRegistry, executionPolicy);
    private final ShaderRuntime runtime = new ShaderRuntimeImpl(
            pipelineRegistry,
            uniformRegistry,
            new RenderSchedulerImpl()
    );

    @Override
    public void onInitializeClient() {
        ShaderLinkDefaultUniforms.register(uniformRegistry, ClientLevel::getOverworldClockTime);
        ShaderLinkGeometryUniformBridge.install(geometryUniformBindings);
        FabricLoader.getInstance()
                .getEntrypoints("shaderlink", ShaderRuntimeInitializer.class)
                .forEach(initializer -> initializer.initialize(runtime));

        ShaderLinkRenderBridge.install(frameRenderer);
        ShaderLinkEntityRenderBridge.install(entityRenderer);
        ShaderLinkBlockRenderBridge.install(blockRenderer);
        ShaderLinkItemRenderBridge.install(itemRenderer);
        ShaderLinkParticleRenderBridge.install(particleRenderer);
        ShaderLinkGuiRenderBridge.install(guiRenderer);
        ShaderLinkTextRenderBridge.install(textRenderer);
        ShaderLinkLineRenderBridge.install(lineRenderer);
        ShaderLinkMapRenderBridge.install(mapRenderer);
        FabricLevelRenderAdapter.register();
        PipelineResources.register(
                pipelineRegistry,
                preparedPipelineRegistry,
                compiledPipelineRegistry,
                executorRegistry,
                geometryUniformBindings,
                this::refreshRenderers
        );
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> IrisPipelineFixes.apply());
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> closeRenderResources());
    }

    private void closeRenderResources() {
        ShaderLinkRenderBridge.uninstall(frameRenderer);
        ShaderLinkEntityRenderBridge.uninstall(entityRenderer);
        ShaderLinkBlockRenderBridge.uninstall(blockRenderer);
        ShaderLinkItemRenderBridge.uninstall(itemRenderer);
        ShaderLinkParticleRenderBridge.uninstall(particleRenderer);
        ShaderLinkGuiRenderBridge.uninstall(guiRenderer);
        ShaderLinkTextRenderBridge.uninstall(textRenderer);
        ShaderLinkLineRenderBridge.uninstall(lineRenderer);
        ShaderLinkMapRenderBridge.uninstall(mapRenderer);
        entityRenderer.reset();
        blockRenderer.reset();
        itemRenderer.reset();
        particleRenderer.reset();
        guiRenderer.reset();
        textRenderer.reset();
        lineRenderer.reset();
        mapRenderer.reset();
        RuntimeException failure = null;

        try {
            compiledPipelineRegistry.close();
        } catch (RuntimeException exception) {
            failure = exception;
        }

        ShaderLinkGeometryUniformBridge.uninstall(geometryUniformBindings);

        try {
            pipelineExecutor.close();
        } catch (RuntimeException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }

        try {
            postCompositeGeometryRenderer.close();
        } catch (RuntimeException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }

        try {
            uniformBufferManager.close();
        } catch (RuntimeException exception) {
            if (failure == null) {
                failure = exception;
            } else {
                failure.addSuppressed(exception);
            }
        }

        if (failure != null) {
            throw failure;
        }
    }

    private void refreshRenderers() {
        pipelineExecutor.reset();
        postCompositeGeometryRenderer.reset();
        frameRenderer.reset();
        entityRenderer.refresh();
        blockRenderer.refresh();
        itemRenderer.refresh();
        particleRenderer.refresh();
        guiRenderer.refresh();
        textRenderer.refresh();
        lineRenderer.refresh();
        mapRenderer.refresh();
        RenderCompatibilityDiagnostics.instance().refresh(compiledPipelineRegistry.pipelines());
    }
}
