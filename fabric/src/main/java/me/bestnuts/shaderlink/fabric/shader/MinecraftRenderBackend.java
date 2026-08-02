package me.bestnuts.shaderlink.fabric.shader;

import com.mojang.blaze3d.PrimitiveTopology;
import com.mojang.blaze3d.pipeline.BindGroupLayout;
import com.mojang.blaze3d.pipeline.CompiledRenderPipeline;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.shaders.ShaderType;
import com.mojang.blaze3d.shaders.UniformType;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;
import me.bestnuts.shaderlink.common.backend.CompiledProgram;
import me.bestnuts.shaderlink.common.backend.RenderBackend;
import me.bestnuts.shaderlink.common.pipeline.PreparedRenderPass;
import me.bestnuts.shaderlink.api.pipeline.RenderPassType;
import me.bestnuts.shaderlink.api.pipeline.RenderState;
import me.bestnuts.shaderlink.api.pipeline.RenderExecutionKind;
import me.bestnuts.shaderlink.fabric.binding.MinecraftGeometryUniformBindings;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import net.minecraft.resources.Identifier;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.EnumMap;
import java.util.Map;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicLong;

public final class MinecraftRenderBackend implements RenderBackend {

    private final MinecraftShaderResourceMapper resourceMapper = new MinecraftShaderResourceMapper();
    private final MinecraftColorTargetStateFactory colorTargets = new MinecraftColorTargetStateFactory();
    private final EntityShaderBindingPolicy entityBindings;
    private final BlockShaderBindingPolicy blockBindings;
    private final ItemShaderBindingPolicy itemBindings;
    private final ParticleShaderBindingPolicy particleBindings;
    private final LineShaderBindingPolicy lineBindings;
    private final MapShaderBindingPolicy mapBindings;
    private final GuiShaderBindingPolicy guiBindings;
    private final GuiTexturedShaderBindingPolicy guiTexturedBindings;
    private final TextShaderBindingPolicy textBindings;
    private final MinecraftDepthStencilStateFactory depthStencil = new MinecraftDepthStencilStateFactory();
    private final MinecraftGeometryUniformBindings geometryUniforms;
    private final AtomicLong shaderGeneration = new AtomicLong();

    public MinecraftRenderBackend(MinecraftGeometryUniformBindings geometryUniforms) {
        this.geometryUniforms = Objects.requireNonNull(geometryUniforms, "geometryUniforms");
        this.entityBindings = new EntityShaderBindingPolicy(geometryUniforms::supports);
        this.blockBindings = new BlockShaderBindingPolicy(geometryUniforms::supports);
        this.itemBindings = new ItemShaderBindingPolicy(geometryUniforms::supports);
        this.particleBindings = new ParticleShaderBindingPolicy(geometryUniforms::supports);
        this.lineBindings = new LineShaderBindingPolicy(geometryUniforms::supports);
        this.mapBindings = new MapShaderBindingPolicy(geometryUniforms::supports);
        this.guiBindings = new GuiShaderBindingPolicy(geometryUniforms::supports);
        this.guiTexturedBindings = new GuiTexturedShaderBindingPolicy(geometryUniforms::supports);
        this.textBindings = new TextShaderBindingPolicy(geometryUniforms::supports);
    }

    @Override
    public CompiledProgram compile(PreparedRenderPass renderPass) {
        PreparedRenderPass pass = Objects.requireNonNull(renderPass, "renderPass");
        RenderSystem.assertOnRenderThread();

        if (pass.definition().type() == RenderPassType.ENTITY) {
            entityBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.BLOCK) {
            blockBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.ITEM) {
            itemBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.PARTICLE) {
            particleBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.LINE) {
            lineBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.MAP) {
            mapBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.GUI) {
            guiBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.GUI_TEXTURED) {
            guiTexturedBindings.validate(pass);
        } else if (pass.definition().type() == RenderPassType.TEXT) {
            textBindings.validate(pass);
        }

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
            Map<MinecraftProgramVariant, MinecraftCompiledProgram.PipelineVariant> variants =
                    compileVariants(pass, vertex, fragment, device);
            variants.keySet().forEach(variant -> registerUniforms(pass, variants.get(variant).pipeline()));
            return new MinecraftCompiledProgram(variants, () -> variants.values().forEach(
                    variant -> geometryUniforms.unregister(variant.pipeline())
            ));
        } catch (java.io.IOException exception) {
            throw new IllegalArgumentException("Invalid Minecraft shader resource", exception);
        }
    }

    private Map<MinecraftProgramVariant, MinecraftCompiledProgram.PipelineVariant> compileVariants(
            PreparedRenderPass pass,
            MinecraftRuntimeShader vertex,
            MinecraftRuntimeShader fragment,
            GpuDevice device
    ) {
        Map<MinecraftProgramVariant, MinecraftCompiledProgram.PipelineVariant> variants =
                new EnumMap<>(MinecraftProgramVariant.class);
        if (pass.definition().type() == RenderPassType.TEXT) {
            for (MinecraftProgramVariant variant : MinecraftProgramVariant.values()) {
                if (variant != MinecraftProgramVariant.DEFAULT && variant != MinecraftProgramVariant.ITEM_FIRST_PERSON) {
                    compileVariant(pass, vertex, fragment, device, variant, variants);
                }
            }
        } else {
            compileVariant(pass, vertex, fragment, device, MinecraftProgramVariant.DEFAULT, variants);
        }
        return variants;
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
        CompiledRenderPipeline compiled = device.precompilePipeline(
                pipeline,
                shaderSource(vertex, fragment)
        );
        if (!compiled.isValid()) {
            String diagnostics = String.join(System.lineSeparator(), device.getLastDebugMessages());
            throw new IllegalStateException(
                    diagnostics.isBlank() ? "GPU pipeline compilation failed" : diagnostics
            );
        }
        variants.put(variant, new MinecraftCompiledProgram.PipelineVariant(pipeline, compiled));
    }

    private void registerUniforms(PreparedRenderPass pass, RenderPipeline pipeline) {
        if (pass.definition().type().executionKind() == RenderExecutionKind.GEOMETRY
                || pass.definition().type().executionKind() == RenderExecutionKind.UI) {
            geometryUniforms.register(pipeline, pass.program().bindings().uniformBlockNames());
        }
    }

    private RenderPipeline pipeline(
            PreparedRenderPass pass,
            Identifier vertexShader,
            Identifier fragmentShader,
            MinecraftProgramVariant variant
    ) {
        RenderState state = pass.definition().renderState();
        RenderPipeline.Builder builder = RenderPipeline.builder()
                .withLocation(Identifier.fromNamespaceAndPath(
                        "shaderlink",
                        "runtime/" + fingerprint(pass) + "/" + variant.name().toLowerCase(java.util.Locale.ROOT)
                ))
                .withVertexShader(vertexShader)
                .withFragmentShader(fragmentShader)
                .withCull(state.cull())
                .withColorTargetState(colorTargets.create(
                        pass.definition().blendMode(),
                        state.colorWrite()
                ));

        if (pass.definition().type() == RenderPassType.ENTITY
                || pass.definition().type() == RenderPassType.ITEM) {
            builder.withVertexBinding(0, DefaultVertexFormat.ENTITY)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(depthStencil.geometry(
                            pass.definition().type(),
                            state.depthTest(),
                            state.depthWrite()
                    ));
        } else if (pass.definition().type() == RenderPassType.BLOCK) {
            builder.withVertexBinding(0, DefaultVertexFormat.BLOCK)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(depthStencil.geometry(
                            RenderPassType.BLOCK,
                            state.depthTest(),
                            state.depthWrite()
                    ));
        } else if (pass.definition().type() == RenderPassType.PARTICLE) {
            builder.withVertexBinding(0, DefaultVertexFormat.PARTICLE)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(depthStencil.geometry(
                            RenderPassType.PARTICLE,
                            state.depthTest(),
                            state.depthWrite()
                    ));
        } else if (pass.definition().type() == RenderPassType.LINE) {
            builder.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR_NORMAL_LINE_WIDTH)
                    .withPrimitiveTopology(PrimitiveTopology.LINES)
                    .withDepthStencilState(depthStencil.geometry(
                            RenderPassType.LINE,
                            state.depthTest(),
                            state.depthWrite()
                    ));
        } else if (pass.definition().type() == RenderPassType.MAP) {
            builder.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS)
                    .withDepthStencilState(depthStencil.geometry(
                            RenderPassType.MAP,
                            state.depthTest(),
                            state.depthWrite()
                    ));
        } else if (pass.definition().type() == RenderPassType.GUI) {
            builder.withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS);
        } else if (pass.definition().type() == RenderPassType.GUI_TEXTURED) {
            builder.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR)
                    .withPrimitiveTopology(PrimitiveTopology.QUADS);
        } else if (pass.definition().type() == RenderPassType.TEXT) {
            variant.shaderDefines().forEach(builder::withShaderDefine);
            if (variant.isBackground()) {
                builder.withVertexBinding(
                        0,
                        variant.isGui() || variant.isSeeThrough()
                                ? DefaultVertexFormat.POSITION_COLOR
                                : DefaultVertexFormat.POSITION_COLOR_LIGHTMAP
                );
            } else if (variant.isGui() || variant.isSeeThrough()) {
                builder.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_COLOR);
            } else {
                builder.withVertexBinding(0, DefaultVertexFormat.POSITION_TEX_LIGHTMAP_COLOR);
            }
            builder.withPrimitiveTopology(PrimitiveTopology.QUADS);
            if (!variant.isGui()) {
                builder.withDepthStencilState(depthStencil.uiGeometry(
                        state.depthTest(),
                        state.depthWrite()
                ));
            }
        } else {
            builder.withPrimitiveTopology(PrimitiveTopology.TRIANGLES);
        }

        List<String> samplers = samplers(pass, variant);
        List<String> uniformBlocks = pass.program().bindings().uniformBlockNames();
        if (!samplers.isEmpty() || !uniformBlocks.isEmpty()) {
            BindGroupLayout.Builder bindGroup = BindGroupLayout.builder();
            samplers.forEach(bindGroup::withSampler);
            uniformBlocks.forEach(name -> bindGroup.withUniform(name, UniformType.UNIFORM_BUFFER));
            builder.withBindGroupLayout(bindGroup.build());
        }

        return builder.build();
    }

    private List<String> samplers(PreparedRenderPass pass, MinecraftProgramVariant variant) {
        if (pass.definition().type() != RenderPassType.TEXT) {
            return pass.program().bindings().samplerNames();
        }
        return pass.program().bindings().samplerNames().stream()
                .filter(variant::usesSampler)
                .toList();
    }

    private com.mojang.blaze3d.shaders.ShaderSource shaderSource(
            MinecraftRuntimeShader vertex,
            MinecraftRuntimeShader fragment
    ) {
        return (identifier, type) -> {
            if (type == vertex.type() && identifier.equals(vertex.identifier())) {
                return vertex.source();
            }
            if (type == fragment.type() && identifier.equals(fragment.identifier())) {
                return fragment.source();
            }
            return null;
        };
    }

    private void requireShaderType(
            MinecraftShaderLocation location,
            ShaderType expected,
            String stage
    ) throws java.io.IOException {
        if (location.type() != expected) {
            throw new java.io.IOException(
                    "Minecraft " + stage + " shader resource has type " + location.type()
            );
        }
    }

    private String fingerprint(PreparedRenderPass pass) {
        MessageDigest digest;

        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is unavailable", exception);
        }

        update(digest, pass.program().vertexSource().resource().toString());
        update(digest, pass.program().vertexSource().content());
        update(digest, pass.program().fragmentSource().resource().toString());
        update(digest, pass.program().fragmentSource().content());
        update(digest, pass.program().bindings().toString());
        update(digest, pass.definition().type().name());
        update(digest, pass.definition().blendMode().name());
        update(digest, pass.definition().renderState().toString());
        return HexFormat.of().formatHex(digest.digest(), 0, 16);
    }

    private void update(MessageDigest digest, String value) {
        digest.update(value.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
    }
}
