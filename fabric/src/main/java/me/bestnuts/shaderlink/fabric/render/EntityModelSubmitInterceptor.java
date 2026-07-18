package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.common.pipeline.CompiledRenderPass;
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
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.joml.Quaternionf;

import java.util.List;
import java.util.Objects;

abstract class EntityModelSubmitInterceptor implements OrderedSubmitNodeCollector {

    private final OrderedSubmitNodeCollector delegate;
    private final List<ScheduledRenderPass> passes;
    private final GeometryRenderTypeFactory renderTypes;

    EntityModelSubmitInterceptor(
            OrderedSubmitNodeCollector delegate,
            List<ScheduledRenderPass> passes,
            GeometryRenderTypeFactory renderTypes
    ) {
        this.delegate = Objects.requireNonNull(delegate, "delegate");
        this.passes = List.copyOf(Objects.requireNonNull(passes, "passes"));
        this.renderTypes = Objects.requireNonNull(renderTypes, "renderTypes");
    }

    protected final OrderedSubmitNodeCollector delegate() {
        return delegate;
    }

    protected final List<ScheduledRenderPass> passes() {
        return passes;
    }

    protected final GeometryRenderTypeFactory renderTypes() {
        return renderTypes;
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
            TextureAtlasSprite sprite,
            int outlineColor,
            ModelFeatureRenderer.CrumblingOverlay crumblingOverlay
    ) {
        delegate.submitModel(
                model,
                state,
                poseStack,
                renderType,
                light,
                overlay,
                color,
                sprite,
                outlineColor,
                crumblingOverlay
        );

        for (ScheduledRenderPass scheduled : passes) {
            CompiledRenderPass pass = scheduled.pass();
            RenderType shaderLinkType = renderTypes.resolve(pass, renderType);
            if (shaderLinkType != null) {
                delegate.submitModel(
                        model,
                        state,
                        poseStack,
                        shaderLinkType,
                        light,
                        overlay,
                        color,
                        sprite,
                        outlineColor,
                        crumblingOverlay
                );
            }
        }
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
    public void submitBreakingBlockModel(PoseStack poseStack, List<BlockStateModelPart> parts, int progress) {
        delegate.submitBreakingBlockModel(poseStack, parts, progress);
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
            List<net.minecraft.client.resources.model.geometry.BakedQuad> quads,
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
