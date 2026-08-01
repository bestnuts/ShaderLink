package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.CompiledPipelineRegistry;
import me.bestnuts.shaderlink.common.pipeline.PipelineCompiler;
import me.bestnuts.shaderlink.common.pipeline.PipelineLoader;
import me.bestnuts.shaderlink.common.pipeline.PipelineRegistryImpl;
import me.bestnuts.shaderlink.common.pipeline.PipelineRuntimeReloader;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipelineRegistry;
import me.bestnuts.shaderlink.fabric.shader.MinecraftRenderBackend26;
import net.fabricmc.fabric.api.resource.v1.ResourceLoader;
import net.fabricmc.fabric.api.resource.v1.reloader.ResourceReloaderKeys;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.PackType;

import java.util.Set;

public final class PipelineResources26 {

    private static final Identifier RELOAD_LISTENER_ID = Identifier.fromNamespaceAndPath("shaderlink", "pipelines");
    private static final Set<RenderPassType> SUPPORTED_TYPES = Set.of(
            RenderPassType.FULLSCREEN,
            RenderPassType.TERRAIN,
            RenderPassType.SKY,
            RenderPassType.STARS,
            RenderPassType.CLOUDS
    );

    private PipelineResources26() {
    }

    public static void register(
            PipelineRegistryImpl registry,
            PreparedPipelineRegistry preparedRegistry,
            CompiledPipelineRegistry compiledRegistry,
            Runnable reloadSuccess
    ) {
        ResourceLoader resources = ResourceLoader.get(PackType.CLIENT_RESOURCES);
        PipelineRuntimeReloader reloader = new PipelineRuntimeReloader(
                new PipelineCompiler(new MinecraftRenderBackend26()),
                registry,
                preparedRegistry,
                compiledRegistry
        );
        resources.registerReloadListener(
                RELOAD_LISTENER_ID,
                new PipelineResourceReloadListener(
                        new PipelineResourceLoader(new PipelineLoader()),
                        new PipelineResourcePreparer(SUPPORTED_TYPES),
                        registry,
                        preparedRegistry,
                        reloader,
                        reloadSuccess
                )
        );
        resources.addListenerOrdering(ResourceReloaderKeys.Client.SHADERS, RELOAD_LISTENER_ID);
    }
}
