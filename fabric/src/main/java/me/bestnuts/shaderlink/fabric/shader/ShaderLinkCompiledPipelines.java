package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.CompiledRenderPipeline;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import org.jspecify.annotations.Nullable;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Compiled pipelines owned by ShaderLink.
 *
 * <p>Minecraft resolves the compiled form of a pipeline through its {@code PipelineCache}, which the
 * shader manager replaces on every resource reload. ShaderLink keeps its own pipelines here instead so
 * that their lifetime follows ShaderLink's reload, and a mixin answers lookups for them first.
 */
public final class ShaderLinkCompiledPipelines {

    private static final Map<RenderPipeline, CompiledRenderPipeline> COMPILED = new ConcurrentHashMap<>();
    private static final Map<CompiledRenderPipeline, RenderPipeline> SOURCES = new ConcurrentHashMap<>();

    private ShaderLinkCompiledPipelines() {
    }

    static void register(RenderPipeline pipeline, CompiledRenderPipeline compiled) {
        RenderPipeline source = Objects.requireNonNull(pipeline, "pipeline");
        CompiledRenderPipeline target = Objects.requireNonNull(compiled, "compiled");
        CompiledRenderPipeline previous = COMPILED.put(source, target);
        if (previous != null) {
            SOURCES.remove(previous);
        }
        SOURCES.put(target, source);
    }

    static void unregister(RenderPipeline pipeline) {
        CompiledRenderPipeline compiled = COMPILED.remove(Objects.requireNonNull(pipeline, "pipeline"));
        if (compiled != null) {
            SOURCES.remove(compiled);
        }
    }

    public static @Nullable CompiledRenderPipeline compiled(RenderPipeline pipeline) {
        return pipeline == null ? null : COMPILED.get(pipeline);
    }

    public static @Nullable RenderPipeline source(CompiledRenderPipeline compiled) {
        return compiled == null ? null : SOURCES.get(compiled);
    }
}
