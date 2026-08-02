package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PipelineCompiler;
import me.bestnuts.shaderlink.common.pipeline.PipelineLoader;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PipelineRuntimeReloader;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.fabric.shader.MinecraftRenderBackend21;
import me.bestnuts.shaderlink.fabric.binding.MinecraftGeometryUniformBindings;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

public final class PipelineResources21 {

    private static final Identifier RELOAD_LISTENER_ID = Identifier.fromNamespaceAndPath("shaderlink", "pipelines");

    private PipelineResources21() {
    }

    public static void register(
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry,
            MinecraftGeometryUniformBindings uniformBindings,
            Runnable refresh
    ) {
        ResourceLoader resources = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        PipelineRuntimeReloader reloader = new PipelineRuntimeReloader(
                new PipelineCompiler(new MinecraftRenderBackend21(uniformBindings)),
                registry,
                preparedRegistry,
                compiledRegistry
        );
        resources.registerReloader(
                RELOAD_LISTENER_ID,
                new PipelineResourceReloadListener21(
                        new PipelineResourceLoader(new PipelineLoader()),
                        new PipelineResourcePreparer(java.util.Set.of(
                                me.bestnuts.shaderlink.api.pipeline.RenderPassType.FULLSCREEN,
                                me.bestnuts.shaderlink.api.pipeline.RenderPassType.BLOCK,
                                me.bestnuts.shaderlink.api.pipeline.RenderPassType.ENTITY,
                                me.bestnuts.shaderlink.api.pipeline.RenderPassType.ITEM,
                                me.bestnuts.shaderlink.api.pipeline.RenderPassType.LINE,
                                me.bestnuts.shaderlink.api.pipeline.RenderPassType.MAP
                        )),
                        registry,
                        preparedRegistry,
                        reloader,
                        refresh
                )
        );
        resources.addReloaderOrdering(ResourceReloaderKeys.Client.SHADERS, RELOAD_LISTENER_ID);
    }
}
