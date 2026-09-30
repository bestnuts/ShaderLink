package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.renderpearl.api.pipeline.ShaderType;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;

record MinecraftRuntimeShader(
        Identifier identifier,
        ShaderType type,
        String source
) {

    MinecraftRuntimeShader {
        Objects.requireNonNull(identifier, "identifier");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(source, "source");
    }

    static MinecraftRuntimeShader create(ShaderType type, String source, long generation) {
        ShaderType shaderType = Objects.requireNonNull(type, "type");
        String shaderSource = Objects.requireNonNull(source, "source");
        if (generation < 0) {
            throw new IllegalArgumentException("generation must not be negative");
        }
        return new MinecraftRuntimeShader(
                Identifier.fromNamespaceAndPath(
                        "shaderlink",
                        "runtime_shader/" + generation + "/" + fingerprint(shaderType, shaderSource)
                                + "/" + shaderType.name().toLowerCase(Locale.ROOT)
                ),
                shaderType,
                shaderSource
        );
    }

    private static String fingerprint(ShaderType type, String source) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            digest.update(type.name().getBytes(StandardCharsets.UTF_8));
            digest.update((byte) 0);
            digest.update(source.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest.digest(), 0, 16);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }
}
