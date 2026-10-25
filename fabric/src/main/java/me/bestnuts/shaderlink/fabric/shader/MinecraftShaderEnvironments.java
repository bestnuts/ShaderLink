package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import me.bestnuts.shaderlink.common.shader.preprocess.PreprocessorEnvironment;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Macros each compile path applies to pack shaders, so binding analysis sees the same branches.
 *
 * <p>Minecraft's SPIR-V compiler adds the variant defines and, depending on the device, the
 * {@code RENDERPEARL_*} macros below. Those and {@code VULKAN} are left unknown, which keeps both of their
 * branches. The OpenGL replay path compiles the source as is, so only the driver's own {@code GL_} and
 * {@code __} macros apply, and those are unknown by default.
 */
public final class MinecraftShaderEnvironments {

    public static final PreprocessorEnvironment OPEN_GL = PreprocessorEnvironment.EMPTY;

    private static final List<String> DEVICE_MACROS = List.of(
            "VULKAN",
            "RENDERPEARL_DEPTH_IS_ZERO_TO_ONE",
            "RENDERPEARL_EXPLICIT_DEPTH_INVARIANCE",
            "RENDERPEARL_INSTANCE_INDEX_INCLUDES_BASE_INSTANCE"
    );
    private static final Map<MinecraftProgramVariant, PreprocessorEnvironment> SPIRV = spirvEnvironments();

    private MinecraftShaderEnvironments() {
    }

    public static PreprocessorEnvironment spirv(MinecraftProgramVariant variant) {
        return SPIRV.get(Objects.requireNonNull(variant, "variant"));
    }

    /**
     * Bindings of a pass compiled by {@link MinecraftRenderBackend} for one variant.
     */
    public static ShaderBindings spirvBindings(PreparedRenderPass pass, MinecraftProgramVariant variant) {
        return Objects.requireNonNull(pass, "pass").program().bindings(spirv(variant));
    }

    /**
     * Bindings of a pass compiled directly for OpenGL by the replay path.
     */
    public static ShaderBindings openGlBindings(PreparedRenderPass pass) {
        return Objects.requireNonNull(pass, "pass").program().bindings(OPEN_GL);
    }

    private static Map<MinecraftProgramVariant, PreprocessorEnvironment> spirvEnvironments() {
        Map<MinecraftProgramVariant, PreprocessorEnvironment> environments = new EnumMap<>(MinecraftProgramVariant.class);
        for (MinecraftProgramVariant variant : MinecraftProgramVariant.values()) {
            PreprocessorEnvironment.Builder builder = PreprocessorEnvironment.builder();
            DEVICE_MACROS.forEach(builder::unknown);
            variant.shaderDefines().forEach(builder::define);
            environments.put(variant, builder.build());
        }
        return Map.copyOf(environments);
    }
}
