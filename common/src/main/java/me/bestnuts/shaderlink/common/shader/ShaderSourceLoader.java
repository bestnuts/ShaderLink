package me.bestnuts.shaderlink.common.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;

import java.io.IOException;
import java.util.Objects;

public final class ShaderSourceLoader {

    private final ShaderSourceReader sourceReader;

    public ShaderSourceLoader(ShaderSourceReader sourceReader) {
        this.sourceReader = Objects.requireNonNull(sourceReader, "sourceReader");
    }

    public ShaderSource load(ShaderResource resource, ShaderStage stage) {
        ShaderResource requestedResource = Objects.requireNonNull(resource, "resource");
        ShaderStage requestedStage = Objects.requireNonNull(stage, "stage");

        try {
            return new ShaderSource(
                    requestedResource,
                    requestedStage,
                    sourceReader.read(requestedResource)
            );
        } catch (IOException exception) {
            throw new ShaderSourceLoadingException(requestedResource, requestedStage, exception);
        }
    }
}
