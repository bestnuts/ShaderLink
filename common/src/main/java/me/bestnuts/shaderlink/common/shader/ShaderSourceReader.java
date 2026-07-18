package me.bestnuts.shaderlink.common.shader;

import me.bestnuts.shaderlink.api.shader.ShaderResource;

import java.io.IOException;

@FunctionalInterface
public interface ShaderSourceReader {

    String read(ShaderResource resource) throws IOException;
}
