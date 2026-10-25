package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Macros each compile path applies to pack shaders, so binding analysis sees the same branches.
 *
 * <p>Minecraft's OpenGL shader compiler adds only the variant defines. The OpenGL replay path compiles
 * the source as is. In both, the driver's own {@code GL_} and {@code __} macros are unknown by default.
 */
public final class MinecraftShaderEnvironments {

    public static final PreprocessorEnvironment OPEN_GL = PreprocessorEnvironment.EMPTY;

    private static final Map<MinecraftProgramVariant, PreprocessorEnvironment> VARIANTS = variantEnvironments();

    private MinecraftShaderEnvironments() {
    }

    public static PreprocessorEnvironment forVariant(MinecraftProgramVariant variant) {
        return VARIANTS.get(Objects.requireNonNull(variant, "variant"));
    }

    /**
     * Bindings of a pass compiled by Minecraft's shader compiler for one variant.
     */
    public static ShaderBindings variantBindings(PreparedRenderPass pass, MinecraftProgramVariant variant) {
        return Objects.requireNonNull(pass, "pass").program().bindings(forVariant(variant));
    }

    /**
     * Bindings of a pass compiled directly for OpenGL by the replay path.
     */
    public static ShaderBindings openGlBindings(PreparedRenderPass pass) {
        return Objects.requireNonNull(pass, "pass").program().bindings(OPEN_GL);
    }

    private static Map<MinecraftProgramVariant, PreprocessorEnvironment> variantEnvironments() {
        Map<MinecraftProgramVariant, PreprocessorEnvironment> environments = new EnumMap<>(MinecraftProgramVariant.class);
        for (MinecraftProgramVariant variant : MinecraftProgramVariant.values()) {
            PreprocessorEnvironment.Builder builder = PreprocessorEnvironment.builder();
            variant.shaderDefines().forEach(builder::define);
            environments.put(variant, builder.build());
        }
        return Map.copyOf(environments);
    }
}
