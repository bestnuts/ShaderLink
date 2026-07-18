package me.bestnuts.shaderlink.common.pipeline;

import me.bestnuts.shaderlink.api.pipeline.RenderPassType;

public final class UnsupportedRenderPassTypeException extends IllegalArgumentException {

    public UnsupportedRenderPassTypeException(String pipelineId, String passName, RenderPassType type) {
        super("Pipeline " + pipelineId + " pass " + passName + " uses unsupported render type " + type);
    }
}
