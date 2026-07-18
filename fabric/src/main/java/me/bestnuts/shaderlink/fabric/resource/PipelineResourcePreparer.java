package me.bestnuts.shaderlink.fabric.resource;

import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.pipeline.PipelinePreparer;
import me.bestnuts.shaderlink.common.pipeline.PreparedPipeline;
import me.bestnuts.shaderlink.common.pipeline.RenderPassSupportPolicy;
import me.bestnuts.shaderlink.common.shader.MojangShaderImportReader;
import me.bestnuts.shaderlink.common.shader.ShaderSourceLoader;
import me.bestnuts.shaderlink.fabric.shader.ResourceManagerShaderSourceReader;
import net.minecraft.server.packs.resources.ResourceManager;

import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Set;

final class PipelineResourcePreparer {

    private final RenderPassSupportPolicy supportPolicy;

    PipelineResourcePreparer() {
        this(Set.of(RenderPassType.FULLSCREEN));
    }

    PipelineResourcePreparer(Collection<RenderPassType> supportedTypes) {
        this.supportPolicy = new RenderPassSupportPolicy(supportedTypes);
    }

    List<PreparedPipeline> prepare(
            ResourceManager resourceManager,
            Collection<? extends ShaderPipeline> pipelines
    ) {
        ResourceManager resources = Objects.requireNonNull(resourceManager, "resourceManager");
        Collection<? extends ShaderPipeline> definitions = Objects.requireNonNull(pipelines, "pipelines");
        supportPolicy.validate(definitions);
        MojangShaderImportReader importReader = new MojangShaderImportReader(
                new ResourceManagerShaderSourceReader(resources)
        );
        PipelinePreparer preparer = new PipelinePreparer(new ShaderSourceLoader(importReader));
        return preparer.prepare(definitions);
    }
}
