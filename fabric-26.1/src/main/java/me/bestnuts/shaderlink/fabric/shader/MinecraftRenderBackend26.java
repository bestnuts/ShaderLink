package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.ColorTargetState;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.DestFactor;
import com.mojang.blaze3d.platform.SourceFactor;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.VertexFormat;
import me.bestnuts.shaderlink.api.pipeline.BlendMode;
import me.bestnuts.shaderlink.api.pipeline.ColorWriteMask;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import me.bestnuts.shaderlink.common.backend.RenderBackend;
import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public final class MinecraftRenderBackend26 implements RenderBackend {

    private final MinecraftShaderResourceMapper resourceMapper = new MinecraftShaderResourceMapper();
    private final AtomicLong shaderGeneration = new AtomicLong();

    @Override
    public CompiledProgram compile(PreparedRenderPass renderPass) {
        PreparedRenderPass pass = Objects.requireNonNull(renderPass, "renderPass");
        RenderSystem.assertOnRenderThread();

        try {
            MinecraftShaderLocation vertexResource = resourceMapper.map(pass.program().vertexSource().resource());
            MinecraftShaderLocation fragmentResource = resourceMapper.map(pass.program().fragmentSource().resource());
            requireShaderType(vertexResource, ShaderType.VERTEX, "vertex");
            requireShaderType(fragmentResource, ShaderType.FRAGMENT, "fragment");
            long generation = shaderGeneration.getAndIncrement();
            MinecraftRuntimeShader vertex = MinecraftRuntimeShader.create(
                    ShaderType.VERTEX,
                    pass.program().vertexSource().content(),
                    generation
            );
            MinecraftRuntimeShader fragment = MinecraftRuntimeShader.create(
                    ShaderType.FRAGMENT,
                    pass.program().fragmentSource().content(),
                    generation
            );
            GpuDevice device = RenderSystem.getDevice();
            RenderPipeline pipeline = pipeline(pass, vertex.identifier(), fragment.identifier());
            CompiledRenderPipeline compiled = device.precompilePipeline(pipeline, shaderSource(vertex, fragment));
            if (!compiled.isValid()) {
                String diagnostics = String.join(System.lineSeparator(), device.getLastDebugMessages());
                throw new IllegalStateException(diagnostics.isBlank() ? "GPU pipeline compilation failed" : diagnostics);
            }
            Map<MinecraftProgramVariant, MinecraftCompiledProgram.PipelineVariant> variants = new EnumMap<>(MinecraftProgramVariant.class);
            variants.put(MinecraftProgramVariant.DEFAULT, new MinecraftCompiledProgram.PipelineVariant(pipeline, compiled));
            return new MinecraftCompiledProgram(variants, () -> {
            });
        } catch (java.io.IOException exception) {
            throw new IllegalArgumentException("Invalid Minecraft shader resource", exception);
        }
    }

    private RenderPipeline pipeline(PreparedRenderPass pass, Identifier vertexShader, Identifier fragmentShader) {
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("shaderlink", "runtime/" + fingerprint(pass)))
                .withVertexShader(vertexShader)
                .withFragmentShader(fragmentShader)
                .withCull(pass.definition().renderState().cull())
                .withColorTargetState(colorTarget(pass.definition().blendMode(), pass.definition().renderState().colorWrite()))
                .withVertexFormat(DefaultVertexFormat.EMPTY, VertexFormat.Mode.TRIANGLES);
        ShaderBindings bindings = MinecraftShaderEnvironments.variantBindings(pass, MinecraftProgramVariant.DEFAULT);
        bindings.samplerNames().forEach(builder::withSampler);
        bindings.uniformBlockNames().forEach(name -> builder.withUniform(name, UniformType.UNIFORM_BUFFER));
        return builder.build();
    }

    private ColorTargetState colorTarget(BlendMode blendMode, ColorWriteMask colorWrite) {
        BlendFunction blend = switch (blendMode) {
            case OPAQUE -> null;
            case ALPHA -> BlendFunction.TRANSLUCENT;
            case ADD -> BlendFunction.ADDITIVE;
            case MULTIPLY -> new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ZERO);
            case SCREEN -> new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR);
        };
        int writeMask = switch (colorWrite) {
            case NONE -> ColorTargetState.WRITE_NONE;
            case RGB -> ColorTargetState.WRITE_COLOR;
            case RGBA -> ColorTargetState.WRITE_ALL;
        };
        return new ColorTargetState(java.util.Optional.ofNullable(blend), writeMask);
    }

    private com.mojang.blaze3d.shaders.ShaderSource shaderSource(MinecraftRuntimeShader vertex, MinecraftRuntimeShader fragment) {
        return (identifier, type) -> {
            if (type == vertex.type() && identifier.equals(vertex.identifier())) return vertex.source();
            if (type == fragment.type() && identifier.equals(fragment.identifier())) return fragment.source();
            return null;
        };
    }

    private void requireShaderType(MinecraftShaderLocation location, ShaderType expected, String stage) throws java.io.IOException {
        if (location.type() != expected) throw new java.io.IOException("Minecraft " + stage + " shader resource has type " + location.type());
    }

    private String fingerprint(PreparedRenderPass pass) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            update(digest, pass.program().vertexSource().content());
            update(digest, pass.program().fragmentSource().content());
            update(digest, pass.definition().toString());
            return HexFormat.of().formatHex(digest.digest(), 0, 16);
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }
    }

    private void update(MessageDigest digest, String value) {
        digest.update(value.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
    }
}
