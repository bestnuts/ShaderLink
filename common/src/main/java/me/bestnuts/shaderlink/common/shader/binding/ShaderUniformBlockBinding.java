package me.bestnuts.shaderlink.common.shader.binding;

import java.util.Objects;
import java.util.regex.Pattern;

public record ShaderUniformBlockBinding(
        String name,
        String signature
) {

    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");

    public ShaderUniformBlockBinding {
        name = requireIdentifier(name);
        signature = requireValue(signature, "signature");
    }

    private static String requireIdentifier(String value) {
        String identifier = Objects.requireNonNull(value, "name");
        if (!IDENTIFIER.matcher(identifier).matches()) {
            throw new IllegalArgumentException("invalid name: " + identifier);
        }
        return identifier;
    }

    private static String requireValue(String value, String name) {
        String result = Objects.requireNonNull(value, name);
        if (result.isBlank()) {
            throw new IllegalArgumentException(name + " must not be blank");
        }
        return result;
    }
}
