package me.bestnuts.shaderlink.api.uniform;

import org.jspecify.annotations.Nullable;

import java.util.Collection;

public interface UniformRegistry {

    void register(UniformBlockProvider provider);

    @Nullable UniformBlockProvider provider(String name);

    Collection<UniformBlockProvider> providers();
}
