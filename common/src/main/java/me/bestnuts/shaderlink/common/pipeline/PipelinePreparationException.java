package me.bestnuts.shaderlink.common.pipeline;

public final class PipelinePreparationException extends RuntimeException {

    public PipelinePreparationException(String pipelineId, String passName, Throwable cause) {
        super("Failed to prepare pipeline " + pipelineId + " pass " + passName, cause);
    }
}
