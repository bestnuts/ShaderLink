package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.Font;
import net.minecraft.client.model.Model;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.MovingBlockRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.gizmos.DrawableGizmoPrimitives;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.state.level.QuadParticleRenderState;
import net.minecraft.client.renderer.texture.UvMapping;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.Objects;

abstract class EntityModelSubmitInterceptor implements OrderedSubmitNodeCollector {

    private final OrderedSubmitNodeCollector delegate;
    private final EntityModelSubmission submission;

    EntityModelSubmitInterceptor(
            OrderedSubmitNodeCollector delegate,
            EntityModelSubmission submission
    ) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.submission = Objects.requireNonNull(submission, "submission");
    }

    protected final OrderedSubmitNodeCollector delegate() {
        return delegate;
    }

    protected final EntityModelSubmission submission() {
        return submission;
    }

    @Override
    public <S> void submitModel(
            Model<? super S> model,
            S state,
            PoseStack poseStack,
            RenderType renderType,
            int light,
            int overlay,
            int color,
            @Nullable UvMapping uvMapping,
            int outlineColor
    ) {
        if (!submission.replacesOriginal(poseStack, color)) {
            delegate.submitModel(model, state, poseStack, renderType, light, overlay, color, uvMapping, outlineColor);
        }
        submission.submit(delegate, model, state, poseStack, renderType, light, overlay, color, uvMapping, outlineColor);
    }

    @Override
    public <S> void submitCrumblingOverlay(
            Model<? super S> model,
            S state,
            PoseStack poseStack,
            RenderType renderType,
            int light,
            int overlay,
            int color,
            ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        delegate.submitCrumblingOverlay(model, state, poseStack, renderType, light, overlay, color, crumblingOverlay);
    }

    @Override
    public void submitTextBackground(
            PoseStack poseStack,
            float x0,
            float y0,
            float x1,
            float y1,
            int color,
            Font.DisplayMode displayMode,
            int light
    ) {
        delegate.submitTextBackground(poseStack, x0, y0, x1, y1, color, displayMode, light);
    }

    @Override
    public void submitShadow(PoseStack poseStack, float radius, List<EntityRenderState.ShadowPiece> pieces) {
        delegate.submitShadow(poseStack, radius, pieces);
    }

    @Override
    public void submitNameTag(
            PoseStack poseStack,
            Vec3 position,
            int yOffset,
            Component text,
            boolean discrete,
            int light,
            CameraRenderState camera
    ) {
        delegate.submitNameTag(poseStack, position, yOffset, text, discrete, light, camera);
    }

    @Override
    public void submitText(
            PoseStack poseStack,
            float x,
            float y,
            FormattedCharSequence text,
            boolean dropShadow,
            Font.DisplayMode displayMode,
            int color,
            int backgroundColor,
            int light,
            int outlineColor
    ) {
        delegate.submitText(
                poseStack,
                x,
                y,
                text,
                dropShadow,
                displayMode,
                color,
                backgroundColor,
                light,
                outlineColor
        );
    }

    @Override
    public void submitFlame(PoseStack poseStack, EntityRenderState state, Quaternionf orientation) {
        delegate.submitFlame(poseStack, state, orientation);
    }

    @Override
    public void submitLeash(PoseStack poseStack, EntityRenderState.LeashState state) {
        delegate.submitLeash(poseStack, state);
    }

    @Override
    public void submitMovingBlock(PoseStack poseStack, MovingBlockRenderState state, int light) {
        delegate.submitMovingBlock(poseStack, state, light);
    }

    @Override
    public void submitBlockModel(
            PoseStack poseStack,
            RenderType renderType,
            List<BlockStateModelPart> parts,
            int[] tints,
            int light,
            int overlay,
            int outlineColor
    ) {
        delegate.submitBlockModel(poseStack, renderType, parts, tints, light, overlay, outlineColor);
    }

    @Override
    public void submitBreakingBlockModel(
            PoseStack poseStack,
            List<BlockStateModelPart> parts,
            int progress,
            boolean isBlockTranslucent
    ) {
        delegate.submitBreakingBlockModel(poseStack, parts, progress, isBlockTranslucent);
    }

    @Override
    public void submitShapeOutline(
            PoseStack poseStack,
            VoxelShape shape,
            RenderType renderType,
            int color,
            float lineWidth,
            boolean highPriority
    ) {
        delegate.submitShapeOutline(poseStack, shape, renderType, color, lineWidth, highPriority);
    }

    @Override
    public void submitItem(
            PoseStack poseStack,
            ItemDisplayContext displayContext,
            int light,
            int overlay,
            int outlineColor,
            int[] tints,
            ItemQuads quads,
            ItemStackRenderState.FoilType foilType
    ) {
        delegate.submitItem(
                poseStack,
                displayContext,
                light,
                overlay,
                outlineColor,
                tints,
                quads,
                foilType
        );
    }

    @Override
    public void submitCustomGeometry(
            PoseStack poseStack,
            RenderType renderType,
            SubmitNodeCollector.CustomGeometryRenderer renderer
    ) {
        delegate.submitCustomGeometry(poseStack, renderType, renderer);
    }

    @Override
    public void submitQuadParticleGroup(QuadParticleRenderState state) {
        delegate.submitQuadParticleGroup(state);
    }

    @Override
    public void submitGizmoPrimitives(
            DrawableGizmoPrimitives.Group group,
            CameraRenderState camera,
            boolean alwaysOnTop
    ) {
        delegate.submitGizmoPrimitives(group, camera, alwaysOnTop);
    }
}
