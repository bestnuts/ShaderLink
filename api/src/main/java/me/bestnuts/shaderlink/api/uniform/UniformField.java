package me.bestnuts.shaderlink.api.uniform;

import java.util.Objects;

public record UniformField(
        String name,
        UniformFieldType type
) {

    public UniformField {
        name = requireName(name);
        Objects.requireNonNull(type, "type");
    }

    private static String requireName(String value) {
        String name = Objects.requireNonNull(value, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        return name;
    }
}
