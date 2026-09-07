package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.jspecify.annotations.Nullable;

import java.util.List;

final class EntityPostCompositeReplay {

    private final EntityModelMeshCapture capture = new EntityModelMeshCapture();
    private final PostCompositeGeometryRenderer renderer;

    EntityPostCompositeReplay(PostCompositeGeometryRenderer renderer) {
        this.renderer = java.util.Objects.requireNonNull(renderer, "renderer");
    }

    <S> void capture(
            Model<? super S> model,
            S state,
            PoseStack poseStack,
            RenderType renderType,
            int light,
            int overlay,
            int color,
            @Nullable TextureAtlasSprite sprite,
            ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay,
            List<CompiledRenderPass> passes
    ) {
        if (!renderer.available()) {
            return;
        }
        try {
            renderer.add(capture.capture(
                    model,
                    state,
                    poseStack,
                    renderType,
                    light,
                    overlay,
                    color,
                    sprite,
                    crumblingOverlay,
                    passes
            ));
        } catch (RuntimeException exception) {
            renderer.disable("entity", exception);
        }
    }

    <S> void captureDepth(
            Model<? super S> model,
            S state,
            PoseStack poseStack,
            RenderType renderType,
            int light,
            int overlay,
            int color,
            @Nullable TextureAtlasSprite sprite,
            ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay
    ) {
        if (!renderer.available()) return;
        if (!(model instanceof PlayerModel playerModel) || !(state instanceof AvatarRenderState avatarState)) return;
        try {
            renderer.addAvatarDepth(capture.captureArms(
                    playerModel,
                    avatarState,
                    poseStack,
                    renderType,
                    light,
                    overlay,
                    color,
                    sprite,
                    crumblingOverlay,
                    List.of()
            ));
        } catch (RuntimeException exception) {
            renderer.disable("avatar depth", exception);
        }
    }
}
