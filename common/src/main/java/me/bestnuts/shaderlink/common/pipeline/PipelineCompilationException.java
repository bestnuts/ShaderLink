package me.bestnuts.shaderlink.common.pipeline;

public final class PipelineCompilationException extends RuntimeException {

    public PipelineCompilationException(String pipelineId, String passName, Throwable cause) {
        super("Failed to compile pipeline " + pipelineId + " pass " + passName, cause);
    }
}
