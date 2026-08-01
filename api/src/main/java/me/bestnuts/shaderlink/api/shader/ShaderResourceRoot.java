package me.bestnuts.shaderlink.api.shader;

import java.util.Arrays;
import java.util.Objects;

public enum ShaderResourceRoot {
    VANILLA("shaders/"),
    SHADERLINK("shaderlink/shaders/");

    private final String path;

    ShaderResourceRoot(String path) {
        this.path = path;
    }

    public String path() {
        return path;
    }

    public boolean contains(ShaderResource resource) {
        return Objects.requireNonNull(resource, "resource").path().startsWith(path);
    }

    public static ShaderResourceRoot resolve(ShaderResource resource) {
        ShaderResource shaderResource = Objects.requireNonNull(resource, "resource");
        return Arrays.stream(values())
                .filter(root -> root.contains(shaderResource))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "unsupported shader resource root: " + shaderResource
                ));
    }
}
