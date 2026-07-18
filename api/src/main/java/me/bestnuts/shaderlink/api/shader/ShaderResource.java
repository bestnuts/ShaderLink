package me.bestnuts.shaderlink.api.shader;

import java.util.Objects;

public record ShaderResource(
        String namespace,
        String path
) {

    public ShaderResource {
        namespace = requirePart(namespace, "namespace");
        path = requirePart(path, "path");
    }

    public static ShaderResource parse(String value) {
        String resource = Objects.requireNonNull(value, "value");
        int separator = resource.indexOf(':');

        if (separator <= 0 || separator != resource.lastIndexOf(':') || separator == resource.length() - 1) {
            throw new IllegalArgumentException("shader resource must be namespaced: " + resource);
        }

        return new ShaderResource(
                resource.substring(0, separator),
                resource.substring(separator + 1)
        );
    }

    private static String requirePart(String value, String name) {
        String part = Objects.requireNonNull(value, name);
        if (part.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return part;
    }

    @Override
    public String toString() {
        return namespace + ":" + path;
    }
}
