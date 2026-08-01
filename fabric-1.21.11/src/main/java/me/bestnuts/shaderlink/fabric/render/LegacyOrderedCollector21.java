package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.BlockStateModel;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

class LegacyOrderedCollector21 implements OrderedSubmitNodeCollector {

    private final OrderedSubmitNodeCollector delegate;
    private final List<ScheduledRenderPass> passes;
    private final LegacyRenderTypeFactory21 renderTypes;

    LegacyOrderedCollector21(OrderedSubmitNodeCollector delegate, List<ScheduledRenderPass> passes, LegacyRenderTypeFactory21 renderTypes) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.passes = List.copyOf(passes);
        this.renderTypes = Objects.requireNonNull(renderTypes, "renderTypes");
    }

    @Override public <S> void submitModel(Model<? super S> model, S state, PoseStack poseStack, RenderType renderType, int light, int overlay, int color, @Nullable TextureAtlasSprite sprite, int outlineColor, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay) {
        delegate.submitModel(model, state, poseStack, renderType, light, overlay, color, sprite, outlineColor, crumblingOverlay);
        for (ScheduledRenderPass scheduled : passes) {
            RenderType customType = renderTypes.resolve(scheduled.pass(), renderType);
            if (customType != null) delegate.submitModel(model, state, poseStack, customType, light, overlay, color, sprite, outlineColor, crumblingOverlay);
        }
    }
    @Override public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) { delegate.submitShadow(poseStack, radius, pieces); }
    @Override public void submitNameTag(PoseStack poseStack, @Nullable Vec3 position, int yOffset, Component text, boolean discrete, int light, double distance, CameraRenderState camera) { delegate.submitNameTag(poseStack, position, yOffset, text, discrete, light, distance, camera); }
    @Override public void submitText(PoseStack poseStack, float x, float y, FormattedCharSequence text, boolean dropShadow, Font.DisplayMode displayMode, int color, int backgroundColor, int light, int outlineColor) { delegate.submitText(poseStack, x, y, text, dropShadow, displayMode, color, backgroundColor, light, outlineColor); }
    @Override public void submitFlame(PoseStack poseStack, EntityRenderState state, Quaternionf orientation) { delegate.submitFlame(poseStack, state, orientation); }
    @Override public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState state) { delegate.submitLeash(poseStack, state); }
    @Override public void submitModelPart(ModelPart part, PoseStack poseStack, RenderType renderType, int light, int overlay, @Nullable TextureAtlasSprite sprite, boolean frontFace, boolean backFace, int outlineColor, ModelFeatureRenderer.@Nullable CrumblingOverlay crumblingOverlay, int color) {
        delegate.submitModelPart(part, poseStack, renderType, light, overlay, sprite, frontFace, backFace, outlineColor, crumblingOverlay, color);
        for (ScheduledRenderPass scheduled : passes) {
            RenderType customType = renderTypes.resolve(scheduled.pass(), renderType);
            if (customType != null) delegate.submitModelPart(part, poseStack, customType, light, overlay, sprite, frontFace, backFace, outlineColor, crumblingOverlay, color);
        }
    }
    @Override public void submitBlock(PoseStack poseStack, BlockState state, int light, int overlay, int outlineColor) { delegate.submitBlock(poseStack, state, light, overlay, outlineColor); }
    @Override public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState state) { delegate.submitMovingBlock(poseStack, state); }
    @Override public void submitBlockModel(PoseStack poseStack, RenderType renderType, BlockStateModel model, float red, float green, float blue, int light, int overlay, int outlineColor) { delegate.submitBlockModel(poseStack, renderType, model, red, green, blue, light, overlay, outlineColor); }
    @Override public void submitItem(PoseStack poseStack, ItemDisplayContext context, int light, int overlay, int outlineColor, int[] tints, List<BakedQuad> quads, RenderType renderType, ItemStackRenderState.FoilType foilType) { delegate.submitItem(poseStack, context, light, overlay, outlineColor, tints, quads, renderType, foilType); }
    @Override public void submitCustomGeometry(PoseStack poseStack, RenderType renderType, SubmitNodeCollector.CustomGeometryRenderer renderer) { delegate.submitCustomGeometry(poseStack, renderType, renderer); }
    @Override public void submitParticleGroup(SubmitNodeCollector.ParticleGroupRenderer renderer) { delegate.submitParticleGroup(renderer); }
}
