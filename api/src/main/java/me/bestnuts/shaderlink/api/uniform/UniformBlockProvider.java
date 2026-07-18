package me.bestnuts.shaderlink.api.uniform;

public interface UniformBlockProvider {

    UniformBlockDefinition definition();

    void write(UniformBlockWriter writer);
}
