package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.common.pipeline.PipelineLoader;
import me.bestnuts.shaderlink.common.pipeline.PipelineCompiler;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PipelineRuntimeReloader;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.fabric.shader.MinecraftRenderBackend;
import me.bestnuts.shaderlink.fabric.binding.MinecraftGeometryUniformBindings;
import me.bestnuts.shaderlink.fabric.render.RenderPassExecutorRegistry;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

import java.util.Objects;

public final class PipelineResources {

    private static final Identifier RELOAD_LISTENER_ID = Identifier.fromNamespaceAndPath("shaderlink", "pipelines");

    private PipelineResources() {
    }

    public static void register(
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry,
            RenderPassExecutorRegistry executorRegistry,
            MinecraftGeometryUniformBindings geometryUniforms,
            Runnable reloadSuccess
    ) {
        PipelineRegistryImpl pipelineRegistry = Objects.requireNonNull(registry, "registry");
        PreparedPipelineRegistry preparedPipelines = Objects.requireNonNull(preparedRegistry, "preparedRegistry");
        CompiledPipelineRegistry compiledPipelines = Objects.requireNonNull(compiledRegistry, "compiledRegistry");
        RenderPassExecutorRegistry executors = Objects.requireNonNull(executorRegistry, "executorRegistry");
        MinecraftGeometryUniformBindings geometryBindings = Objects.requireNonNull(
                geometryUniforms,
                "geometryUniforms"
        );
        Runnable successCallback = Objects.requireNonNull(reloadSuccess, "reloadSuccess");
        PipelineResourceLoader resourceLoader = new PipelineResourceLoader(new PipelineLoader());
        ResourceLoader clientResources = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        PipelineRuntimeReloader runtimeReloader = new PipelineRuntimeReloader(
                new PipelineCompiler(new MinecraftRenderBackend(geometryBindings)),
                pipelineRegistry,
                preparedPipelines,
                compiledPipelines
        );

        clientResources.registerReloadListener(
                RELOAD_LISTENER_ID,
                new PipelineResourceReloadListener(
                        resourceLoader,
                        new PipelineResourcePreparer(executors.supportedTypes()),
                        pipelineRegistry,
                        preparedPipelines,
                        runtimeReloader,
                        successCallback
                )
        );
        clientResources.addListenerOrdering(ResourceReloaderKeys.Client.SHADERS, RELOAD_LISTENER_ID);
    }
}
