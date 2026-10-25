package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.fabric.shader.MinecraftProgramVariant;
import me.bestnuts.shaderlink.fabric.shader.MinecraftShaderEnvironments;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.mixin.accessor.RenderSetupAccessor;
import me.bestnuts.shaderlink.fabric.mixin.accessor.RenderTypeAccessor;
import me.bestnuts.shaderlink.fabric.mixin.accessor.RenderTypeInvoker;
import me.bestnuts.shaderlink.fabric.mixin.accessor.TextureBindingAccessor;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

final class GeometryRenderTypeFactory {

    private final String namePrefix;
    private final GeometryPipelineSelector pipelineSelector;
    private final Map<CompiledRenderPass, Map<RenderType, Optional<RenderType>>> cache = new IdentityHashMap<>();

    GeometryRenderTypeFactory(String namePrefix) {
        this(namePrefix, (program, pass, original) -> new GeometryPipelineSelection(
                program.pipeline(),
                MinecraftShaderEnvironments.spirvBindings(pass.prepared(), MinecraftProgramVariant.DEFAULT)
                        .samplerNames()
        ));
    }

    GeometryRenderTypeFactory(
            String namePrefix,
            GeometryPipelineSelector pipelineSelector
    ) {
        String prefix = Objects.requireNonNull(namePrefix, "namePrefix");
        if (prefix.isBlank()) {
            throw new IllegalArgumentException("namePrefix must not be blank");
        }
        this.namePrefix = prefix;
        this.pipelineSelector = Objects.requireNonNull(pipelineSelector, "pipelineSelector");
    }

    @Nullable RenderType resolve(CompiledRenderPass pass, RenderType original) {
        CompiledRenderPass renderPass = Objects.requireNonNull(pass, "pass");
        RenderType originalType = Objects.requireNonNull(original, "original");
        Map<RenderType, Optional<RenderType>> passCache = cache.computeIfAbsent(
                renderPass,
                ignored -> new IdentityHashMap<>()
        );
        return passCache.computeIfAbsent(
                originalType,
                type -> Optional.ofNullable(create(renderPass, type))
        ).orElse(null);
    }

    void clear() {
        cache.clear();
    }

    private @Nullable RenderType create(CompiledRenderPass pass, RenderType original) {
        if (!(pass.program() instanceof MinecraftCompiledProgram program)) {
            throw new IllegalArgumentException("Geometry pass was not compiled by MinecraftRenderBackend");
        }

        RenderSetup originalSetup = ((RenderTypeAccessor) original).shaderlink$state();
        RenderSetupAccessor state = (RenderSetupAccessor) (Object) originalSetup;
        GeometryPipelineSelection selection = pipelineSelector.select(program, pass, original);
        List<String> samplers = selection.samplerNames();
        RenderSetup.RenderSetupBuilder builder = RenderSetup.builder(selection.pipeline());

        if (!copyTextures(builder, state.shaderlink$textures(), samplers)) {
            return null;
        }
        if (samplers.contains("Sampler1")) {
            if (!state.shaderlink$useOverlay()) {
                return null;
            }
            builder.useOverlay();
        }
        if (samplers.contains("Sampler2")) {
            if (!state.shaderlink$useLightmap()) {
                return null;
            }
            builder.useLightmap();
        }
        if (state.shaderlink$affectsCrumbling()) {
            builder.affectsCrumbling();
        }
        if (state.shaderlink$sortOnUpload()) {
            builder.sortOnUpload();
        }
        if (state.shaderlink$forceSolidModelPhase()) {
            builder.withForcedSolidModelPhase();
        }
        String outlineTexture = state.shaderlink$outlineTextureName();
        if (outlineTexture == null) {
            builder.setOutline(state.shaderlink$outlineProperty());
        } else {
            builder.setOutline(state.shaderlink$outlineProperty(), outlineTexture);
        }

        // The original's order-independent transparency pipelines are not copied. A render type that
        // carries them is drawn through those vanilla pipelines instead of the ShaderLink one.
        RenderSetup setup = builder
                .setLayeringTransform(state.shaderlink$layeringTransform())
                .setTextureTransform(state.shaderlink$textureTransform())
                .createRenderSetup();
        String name = namePrefix + pass.prepared().definition().name();
        return RenderTypeInvoker.shaderlink$create(name, setup);
    }

    private boolean copyTextures(
            RenderSetup.RenderSetupBuilder builder,
            Map<String, Object> textures,
            List<String> samplers
    ) {
        for (String sampler : samplers) {
            if (sampler.equals("Sampler1") || sampler.equals("Sampler2")) {
                continue;
            }
            Object binding = textures.get(sampler);
            if (binding == null) {
                return false;
            }
            TextureBindingAccessor texture = (TextureBindingAccessor) binding;
            builder.withTexture(sampler, texture.shaderlink$location(), texture.shaderlink$sampler());
        }
        return true;
    }
}
