package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PipelineCompiler;
import me.bestnuts.shaderlink.common.pipeline.PipelineLoader;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PipelineRuntimeReloader;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.fabric.shader.MinecraftRenderBackend21;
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
            CompiledPipelineRegistry compiledRegistry
    ) {
        ResourceLoader resources = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        PipelineRuntimeReloader reloader = new PipelineRuntimeReloader(
                new PipelineCompiler(new MinecraftRenderBackend21()),
                registry,
                preparedRegistry,
                compiledRegistry
        );
        resources.registerReloader(
                RELOAD_LISTENER_ID,
                new PipelineResourceReloadListener21(
                        new PipelineResourceLoader(new PipelineLoader()),
                        new PipelineResourcePreparer(),
                        registry,
                        preparedRegistry,
                        reloader,
                        () -> {
                        }
                )
        );
        resources.addReloaderOrdering(ResourceReloaderKeys.Client.SHADERS, RELOAD_LISTENER_ID);
    }
}
