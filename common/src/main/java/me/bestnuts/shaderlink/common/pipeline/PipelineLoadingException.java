package me.bestnuts.shaderlink.common.pipeline;

public final class PipelineLoadingException extends RuntimeException {

    public PipelineLoadingException(String message) {
        super(message);
    }

    public PipelineLoadingException(String message, Throwable cause) {
        super(message, cause);
    }
}
