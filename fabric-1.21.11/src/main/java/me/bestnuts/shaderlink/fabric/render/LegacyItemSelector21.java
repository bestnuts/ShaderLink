package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import me.bestnuts.shaderlink.api.pipeline.ItemTextureMarker;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYAbove;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYBelow;
import me.bestnuts.shaderlink.api.pipeline.ItemSelector;
import me.bestnuts.shaderlink.api.pipeline.ItemSelectorGroup;
import me.bestnuts.shaderlink.api.pipeline.ItemVertexColor;
import me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor.LegacySpriteContentsAccessor;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class LegacyItemSelector21 {

    private final Map<ItemSelector, Map<BakedQuad, Boolean>> cache = new HashMap<>();

    boolean matches(List<BakedQuad> quads, PoseStack.Pose pose, int[] tintLayers, List<ItemSelector> selectors) {
        for (ItemSelector selector : selectors) {
            for (BakedQuad quad : quads) {
                if (matches(quad, pose, tintLayers, selector)) return true;
            }
        }
        return false;
    }

    private boolean matches(BakedQuad quad, PoseStack.Pose pose, int[] tintLayers, ItemSelector selector) {
        if (selector instanceof ItemSelectorGroup group) return group.matches(child -> matches(quad, pose, tintLayers, child));
        if (selector instanceof ItemVertexColor color) {
            int index = quad.tintIndex();
            int tint = quad.isTinted() && index >= 0 && index < tintLayers.length ? tintLayers[index] : -1;
            return color.matches(tint);
        }
        if (selector instanceof ItemTextureMarker marker) {
            return cache.computeIfAbsent(selector, ignored -> new IdentityHashMap<>())
                    .computeIfAbsent(quad, bakedQuad -> contains(bakedQuad, marker));
        }
        boolean below = selector instanceof ItemPositionYBelow;
        float limit = below
                ? ((ItemPositionYBelow) selector).value()
                : ((ItemPositionYAbove) selector).value();
        Vector3f transformed = new Vector3f();
        for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
            pose.pose().transformPosition(quad.position(vertex), transformed);
            if (below ? transformed.y() < limit : transformed.y() > limit) return true;
        }
        return false;
    }

    void clear() {
        cache.clear();
    }

    private boolean contains(BakedQuad quad, ItemTextureMarker marker) {
        TextureAtlasSprite sprite = quad.sprite();
        SpriteContents contents = sprite.contents();
        NativeImage image = ((LegacySpriteContentsAccessor) (Object) contents).shaderlink$image();
        for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
            long uv = quad.packedUV(vertex);
            int x = pixel(UVPair.unpackU(uv), sprite.getU0(), sprite.getU1(), contents.width());
            int y = pixel(UVPair.unpackV(uv), sprite.getV0(), sprite.getV1(), contents.height());
            for (int frameY = y; frameY < image.getHeight(); frameY += contents.height()) {
                for (int frameX = x; frameX < image.getWidth(); frameX += contents.width()) {
                    if (marker.matches(image.getPixel(frameX, frameY))) return true;
                }
            }
        }
        return false;
    }

    private int pixel(float value, float min, float max, int size) {
        return Math.clamp((int) ((value - min) / (max - min) * size), 0, size - 1);
    }
}
