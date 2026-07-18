package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.RenderPass;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.ShaderPipeline;

import java.util.Collection;
import java.util.Objects;
import java.util.Set;

public final class RenderPassSupportPolicy {

    private final Set<RenderPassType> supportedTypes;

    public RenderPassSupportPolicy(Collection<RenderPassType> supportedTypes) {
        this.supportedTypes = Set.copyOf(Objects.requireNonNull(supportedTypes, "supportedTypes"));
    }

    public void validate(Collection<? extends ShaderPipeline> pipelines) {
        for (ShaderPipeline pipeline : Objects.requireNonNull(pipelines, "pipelines")) {
            ShaderPipeline definition = Objects.requireNonNull(pipeline, "pipeline");
            for (RenderPass pass : definition.passes()) {
                if (!supportedTypes.contains(pass.type())) {
                    throw new UnsupportedRenderPassTypeException(
                            definition.id(),
                            pass.name(),
                            pass.type()
                    );
                }
            }
        }
    }

    public Set<RenderPassType> supportedTypes() {
        return supportedTypes;
    }
}
