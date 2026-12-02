package me.bestnuts.shaderlink.fabric.shader;

import me.bestnuts.shaderlink.common.shader.binding.ShaderBindings;
import com.mojang.blaze3d.pipeline.BlendFunction;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.platform.DepthTestFunction;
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
import me.bestnuts.shaderlink.api.pipeline.DepthTest;
import me.bestnuts.shaderlink.api.pipeline.ItemRenderMode;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import me.bestnuts.shaderlink.common.backend.RenderBackend;
import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.fabric.binding.MinecraftGeometryUniformBindings;
import me.bestnuts.shaderlink.fabric.compat.IrisPipelineBypass21;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.EnumMap;
import java.util.HexFormat;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public final class MinecraftRenderBackend21 implements RenderBackend {

    private final MinecraftShaderResourceMapper resourceMapper = new MinecraftShaderResourceMapper();
    private final AtomicLong shaderGeneration = new AtomicLong();
    private final MinecraftGeometryUniformBindings uniformBindings;
    private final MapShaderBindingPolicy mapBindings;

    public MinecraftRenderBackend21(MinecraftGeometryUniformBindings uniformBindings) {
        this.uniformBindings = Objects.requireNonNull(uniformBindings, "uniformBindings");
        this.mapBindings = new MapShaderBindingPolicy(uniformBindings::supports);
    }

    @Override
    public CompiledProgram compile(PreparedRenderPass renderPass) {
        PreparedRenderPass pass = Objects.requireNonNull(renderPass, "renderPass");
        RenderSystem.assertOnRenderThread();
        if (pass.definition().type() == RenderPassType.ENTITY
                && (!pass.definition().itemSelectors().isEmpty()
                || pass.definition().itemRenderMode() != ItemRenderMode.OVERLAY)) {
            throw new IllegalArgumentException("Entity selectors and mode require Minecraft 26.3 or later");
        }
        if (pass.definition().type() == RenderPassType.MAP) {
            mapBindings.validate(MinecraftShaderEnvironments.variantBindings(pass, MinecraftProgramVariant.DEFAULT));
        }

        try {
            MinecraftShaderLocation vertexResource = resourceMapper.map(pass.program().vertexSource().resource());
            MinecraftShaderLocation fragmentResource = resourceMapper.map(pass.program().fragmentSource().resource());
            requireShaderType(vertexResource, ShaderType.VERTEX, "vertex");
            requireShaderType(fragmentResource, ShaderType.FRAGMENT, "fragment");
            long generation = shaderGeneration.getAndIncrement();
            MinecraftRuntimeShader vertex = MinecraftRuntimeShader.create(ShaderType.VERTEX, pass.program().vertexSource().content(), generation);
            MinecraftRuntimeShader fragment = MinecraftRuntimeShader.create(ShaderType.FRAGMENT, pass.program().fragmentSource().content(), generation);
            GpuDevice device = RenderSystem.getDevice();
            Map<MinecraftProgramVariant, MinecraftCompiledProgram.PipelineVariant> variants = new EnumMap<>(MinecraftProgramVariant.class);
            compileVariant(pass, vertex, fragment, device, MinecraftProgramVariant.DEFAULT, variants);
            if (pass.definition().type() == RenderPassType.ITEM) {
                compileVariant(pass, vertex, fragment, device, MinecraftProgramVariant.ITEM_FIRST_PERSON, variants);
            }
            if (pass.definition().type().executionKind() != me.bestnuts.shaderlink.api.pipeline.RenderExecutionKind.POST_PROCESS) {
                variants.forEach((variant, compiled) -> uniformBindings.register(
                        compiled.pipeline(),
                        MinecraftShaderEnvironments.variantBindings(pass, variant).uniformBlockNames()
                ));
            }
            return new MinecraftCompiledProgram(variants, () -> variants.values().forEach(variant -> uniformBindings.unregister(variant.pipeline())));
        } catch (java.io.IOException exception) {
            throw new IllegalArgumentException("Invalid Minecraft shader resource", exception);
        }
    }

    private void compileVariant(
            PreparedRenderPass pass,
            MinecraftRuntimeShader vertex,
            MinecraftRuntimeShader fragment,
            GpuDevice device,
            MinecraftProgramVariant variant,
            Map<MinecraftProgramVariant, MinecraftCompiledProgram.PipelineVariant> variants
    ) {
        RenderPipeline pipeline = pipeline(pass, vertex.identifier(), fragment.identifier(), variant);
        CompiledRenderPipeline compiled = IrisPipelineBypass21.call(pipeline, () -> device.precompilePipeline(pipeline, shaderSource(vertex, fragment)));
        if (!compiled.isValid()) {
            String diagnostics = String.join(System.lineSeparator(), device.getLastDebugMessages());
            throw new IllegalStateException(diagnostics.isBlank() ? "GPU pipeline compilation failed" : diagnostics);
        }
        variants.put(variant, new MinecraftCompiledProgram.PipelineVariant(pipeline, compiled));
    }

    private RenderPipeline pipeline(
            PreparedRenderPass pass,
            Identifier vertexShader,
            Identifier fragmentShader,
            MinecraftProgramVariant variant
    ) {
        RenderPassType type = pass.definition().type();
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath("shaderlink", "runtime/" + fingerprint(pass) + "/" + variant.name().toLowerCase(Locale.ROOT)))
                .withVertexShader(vertexShader)
                .withFragmentShader(fragmentShader)
                .withCull(pass.definition().renderState().cull())
                .withVertexFormat(vertexFormat(type), primitiveMode(type))
                .withDepthTestFunction(depthTest(pass.definition().renderState().depthTest()))
                .withDepthWrite(pass.definition().renderState().depthWrite());
        BlendFunction blend = blend(pass.definition().blendMode());
        if (blend != null) builder.withBlend(blend);
        ColorWriteMask colorWrite = pass.definition().renderState().colorWrite();
        builder.withColorWrite(colorWrite != ColorWriteMask.NONE, colorWrite == ColorWriteMask.RGBA);
        ShaderBindings bindings = MinecraftShaderEnvironments.variantBindings(pass, variant);
        bindings.samplerNames().forEach(builder::withSampler);
        bindings.uniformBlockNames().forEach(name -> builder.withUniform(name, UniformType.UNIFORM_BUFFER));
        variant.shaderDefines().forEach(builder::withShaderDefine);
        return builder.build();
    }

    private VertexFormat vertexFormat(RenderPassType type) {
        return switch (type) {
            case BLOCK, TERRAIN -> DefaultVertexFormat.BLOCK;
            case ENTITY, ITEM -> DefaultVertexFormat.NEW_ENTITY;
            case PARTICLE -> DefaultVertexFormat.PARTICLE;
            case LINE -> DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH;
            case MAP -> DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
            case FULLSCREEN, SKY, STARS, CLOUDS -> DefaultVertexFormat.EMPTY;
            case GUI, GUI_TEXTURED, TEXT -> DefaultVertexFormat.POSITION_COLOR_TEX_LIGHTMAP;
        };
    }

    private VertexFormat.Mode primitiveMode(RenderPassType type) {
        if (type == RenderPassType.FULLSCREEN) return VertexFormat.Mode.TRIANGLES;
        if (type == RenderPassType.LINE) return VertexFormat.Mode.LINES;
        return VertexFormat.Mode.QUADS;
    }

    private DepthTestFunction depthTest(DepthTest depthTest) {
        return switch (depthTest) {
            case ALWAYS -> DepthTestFunction.NO_DEPTH_TEST;
            case LESS -> DepthTestFunction.LESS_DEPTH_TEST;
            case LESS_EQUAL -> DepthTestFunction.LEQUAL_DEPTH_TEST;
            case EQUAL -> DepthTestFunction.EQUAL_DEPTH_TEST;
            case GREATER -> DepthTestFunction.GREATER_DEPTH_TEST;
            case NOT_EQUAL, GREATER_EQUAL, NEVER -> throw new IllegalArgumentException("Depth test is unsupported on Minecraft 1.21.11: " + depthTest);
        };
    }

    private BlendFunction blend(BlendMode blendMode) {
        return switch (blendMode) {
            case OPAQUE -> null;
            case ALPHA -> BlendFunction.TRANSLUCENT;
            case ADD -> BlendFunction.ADDITIVE;
            case MULTIPLY -> new BlendFunction(SourceFactor.DST_COLOR, DestFactor.ZERO);
            case SCREEN -> new BlendFunction(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_COLOR);
        };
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
