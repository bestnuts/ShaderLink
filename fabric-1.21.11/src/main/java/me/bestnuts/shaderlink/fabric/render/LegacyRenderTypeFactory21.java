package me.bestnuts.shaderlink.fabric.render;

import me.bestnuts.shaderlink.fabric.shader.MinecraftShaderEnvironments;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import me.bestnuts.shaderlink.fabric.shader.MinecraftCompiledProgram;
import me.bestnuts.shaderlink.fabric.shader.MinecraftProgramVariant;
import me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor.LegacyRenderSetupAccessor;
import me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor.LegacyRenderTypeAccessor;
import me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor.LegacyTextureBindingAccessor;
import net.minecraft.client.renderer.rendertype.OutputTarget;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import org.jspecify.annotations.Nullable;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

final class LegacyRenderTypeFactory21 {

    private final String namePrefix;
    private final boolean mainTarget;
    private final MinecraftProgramVariant variant;
    private final Map<CompiledRenderPass, Map<RenderType, Optional<RenderType>>> cache = new IdentityHashMap<>();

    LegacyRenderTypeFactory21(String namePrefix) {
        this(namePrefix, false, MinecraftProgramVariant.DEFAULT);
    }

    LegacyRenderTypeFactory21(String namePrefix, boolean mainTarget) {
        this(namePrefix, mainTarget, MinecraftProgramVariant.DEFAULT);
    }

    LegacyRenderTypeFactory21(String namePrefix, boolean mainTarget, MinecraftProgramVariant variant) {
        this.namePrefix = Objects.requireNonNull(namePrefix, "namePrefix");
        this.mainTarget = mainTarget;
        this.variant = Objects.requireNonNull(variant, "variant");
    }

    @Nullable RenderType resolve(CompiledRenderPass pass, RenderType original) {
        Map<RenderType, Optional<RenderType>> passCache = cache.computeIfAbsent(pass, ignored -> new IdentityHashMap<>());
        return passCache.computeIfAbsent(original, type -> Optional.ofNullable(create(pass, type))).orElse(null);
    }

    void clear() {
        cache.clear();
    }

    private @Nullable RenderType create(CompiledRenderPass pass, RenderType original) {
        if (!(pass.program() instanceof MinecraftCompiledProgram program)) throw new IllegalArgumentException("Pass was not compiled by MinecraftRenderBackend21");
        LegacyRenderSetupAccessor state = (LegacyRenderSetupAccessor) (Object) ((LegacyRenderTypeAccessor) original).shaderlink$state();
        List<String> samplers = MinecraftShaderEnvironments.variantBindings(pass.prepared(), variant).samplerNames();
        RenderSetup.RenderSetupBuilder builder = RenderSetup.builder(program.pipeline(variant));
        if (!copyTextures(builder, state.shaderlink$textures(), samplers)) return null;
        if (samplers.contains("Sampler1")) {
            if (!state.shaderlink$useOverlay()) return null;
            builder.useOverlay();
        }
        if (samplers.contains("Sampler2")) {
            if (!state.shaderlink$useLightmap()) return null;
            builder.useLightmap();
        }
        if (state.shaderlink$affectsCrumbling()) builder.affectsCrumbling();
        if (state.shaderlink$sortOnUpload()) builder.sortOnUpload();
        RenderSetup setup = builder
                .setLayeringTransform(state.shaderlink$layeringTransform())
                .setOutputTarget(mainTarget ? OutputTarget.MAIN_TARGET : state.shaderlink$outputTarget())
                .setTextureTransform(state.shaderlink$textureTransform())
                .createRenderSetup();
        return RenderType.create(namePrefix + pass.prepared().definition().name(), setup);
    }

    private boolean copyTextures(RenderSetup.RenderSetupBuilder builder, Map<String, Object> textures, List<String> samplers) {
        for (String sampler : samplers) {
            if (sampler.equals("Sampler1") || sampler.equals("Sampler2")) continue;
            Object binding = textures.get(sampler);
            if (binding == null) return false;
            LegacyTextureBindingAccessor texture = (LegacyTextureBindingAccessor) binding;
            builder.withTexture(sampler, texture.shaderlink$location(), texture.shaderlink$sampler());
        }
        return true;
    }
}
