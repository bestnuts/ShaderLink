package me.bestnuts.shaderlink.common.uniform;

import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformRegistry;
import org.jspecify.annotations.Nullable;

import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;

public final class UniformRegistryImpl implements UniformRegistry {

    private final Map<String, UniformBlockProvider> providers = new ConcurrentHashMap<>();

    @Override
    public void register(UniformBlockProvider provider) {
        UniformBlockProvider registeredProvider = Objects.requireNonNull(provider, "provider");
        UniformBlockDefinition definition = Objects.requireNonNull(
                registeredProvider.definition(),
                "provider definition"
        );
        String name = requireName(definition.name());

        if (providers.putIfAbsent(name, registeredProvider) != null) {
            throw new IllegalStateException("Uniform provider already registered: " + name);
        }
    }

    @Override
    public @Nullable UniformBlockProvider provider(String name) {
        return providers.get(requireName(name));
    }

    @Override
    public Collection<UniformBlockProvider> providers() {
        return List.copyOf(providers.values());
    }

    private static String requireName(String value) {
        String name = Objects.requireNonNull(value, "uniform name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("uniform name must not be blank");
        }
        return name;
    }
}
