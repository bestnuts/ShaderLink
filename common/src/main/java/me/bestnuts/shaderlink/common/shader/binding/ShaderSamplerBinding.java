package me.bestnuts.shaderlink.common.shader.binding;

import java.util.Objects;
import java.util.regex.Pattern;

public record ShaderSamplerBinding(
        String name,
        String type
) {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    public ShaderSamplerBinding {
        name = requireIdentifier(name, "name");
        type = requireIdentifier(type, "type");
    }

    private static String requireIdentifier(String value, String name) {
        String identifier = Objects.requireNonNull(value, name);
        if (!IDENTIFIER.matcher(identifier).matches()) {
            throw new IllegalArgumentException("invalid " + name + ": " + identifier);
        }
        return identifier;
    }
}
