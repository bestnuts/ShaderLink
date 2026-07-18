package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.RenderPass;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.api.shader.ShaderResource;
import me.bestnuts.shaderlink.common.shader.ShaderSource;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.common.shader.ShaderStage;
import me.bestnuts.shaderlink.common.shader.binding.GlslBindingAnalyzer;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.Locale;

public final class PipelinePreparer {

    private final ShaderSourceLoader sourceLoader;
    private final GlslBindingAnalyzer bindingAnalyzer;

    public PipelinePreparer(ShaderSourceLoader sourceLoader) {
        this(sourceLoader, new GlslBindingAnalyzer());
    }

    PipelinePreparer(ShaderSourceLoader sourceLoader, GlslBindingAnalyzer bindingAnalyzer) {
        this.sourceLoader = Objects.requireNonNull(sourceLoader, "sourceLoader");
        this.bindingAnalyzer = Objects.requireNonNull(bindingAnalyzer, "bindingAnalyzer");
    }

    public List<PreparedPipeline> prepare(Collection<? extends ShaderPipeline> pipelines) {
        Collection<? extends ShaderPipeline> definitions = Objects.requireNonNull(pipelines, "pipelines");
        Map<ShaderKey, ShaderSource> sourceCache = new HashMap<>();
        Set<String> pipelineIds = new HashSet<>();
        List<PreparedPipeline> preparedPipelines = new ArrayList<>(definitions.size());

        for (ShaderPipeline pipeline : definitions) {
            ShaderPipeline definition = Objects.requireNonNull(pipeline, "pipeline");
            if (!pipelineIds.add(definition.id())) {
                throw new IllegalArgumentException("Duplicate pipeline: " + definition.id());
            }
            preparedPipelines.add(prepare(definition, sourceCache));
        }

        return List.copyOf(preparedPipelines);
    }

    private PreparedPipeline prepare(ShaderPipeline pipeline, Map<ShaderKey, ShaderSource> sourceCache) {
        List<PreparedRenderPass> preparedPasses = new ArrayList<>(pipeline.passes().size());

        for (RenderPass pass : pipeline.passes()) {
            try {
                ShaderSource vertexSource = source(
                        pass.program().vertexShader(),
                        ShaderStage.VERTEX,
                        ".vsh",
                        sourceCache
                );
                ShaderSource fragmentSource = source(
                        pass.program().fragmentShader(),
                        ShaderStage.FRAGMENT,
                        ".fsh",
                        sourceCache
                );
                PreparedShaderProgram program = new PreparedShaderProgram(
                        pass.program(),
                        vertexSource,
                        fragmentSource,
                        bindingAnalyzer.analyze(vertexSource).merge(bindingAnalyzer.analyze(fragmentSource))
                );
                preparedPasses.add(new PreparedRenderPass(pass, program));
            } catch (RuntimeException exception) {
                throw new PipelinePreparationException(pipeline.id(), pass.name(), exception);
            }
        }

        return new PreparedPipeline(pipeline, preparedPasses);
    }

    private ShaderSource source(
            ShaderResource resource,
            ShaderStage stage,
            String extension,
            Map<ShaderKey, ShaderSource> sourceCache
    ) {
        if (!resource.path().startsWith("shaders/")) {
            throw new IllegalArgumentException("shader resource must be inside shaders/: " + resource);
        }
        if (!resource.path().endsWith(extension)) {
            throw new IllegalArgumentException(
                    stage.name().toLowerCase(Locale.ROOT) + " shader must end with " + extension
            );
        }

        ShaderKey key = new ShaderKey(resource, stage);
        return sourceCache.computeIfAbsent(key, ignored -> sourceLoader.load(resource, stage));
    }

    private record ShaderKey(ShaderResource resource, ShaderStage stage) {
    }
}
