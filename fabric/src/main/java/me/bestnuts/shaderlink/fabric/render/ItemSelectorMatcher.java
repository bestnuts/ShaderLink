package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import me.bestnuts.shaderlink.api.pipeline.ItemSelectorGroup;
import me.bestnuts.shaderlink.api.pipeline.ItemVertexColor;
import me.bestnuts.shaderlink.api.pipeline.ItemTextureMarker;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYAbove;
import me.bestnuts.shaderlink.api.pipeline.ItemPositionYBelow;
import me.bestnuts.shaderlink.api.pipeline.ItemSelector;
import me.bestnuts.shaderlink.fabric.mixin.accessor.SpriteContentsAccessor;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class ItemSelectorMatcher {

    private final Map<ItemSelector, Map<BakedQuad, Boolean>> cache = new HashMap<>();

    boolean matches(BakedQuad quad, PoseStack.Pose pose, QuadInstance instance, List<ItemSelector> selectors) {
        for (ItemSelector selector : selectors) {
            if (matches(quad, pose, instance, selector)) return true;
        }
        return false;
    }

    private boolean matches(BakedQuad quad, PoseStack.Pose pose, QuadInstance instance, ItemSelector selector) {
        if (selector instanceof ItemSelectorGroup group) return group.matches(child -> matches(quad, pose, instance, child));
        if (selector instanceof ItemVertexColor color) {
            for (int vertex = 0; vertex < BakedQuad.VERTEX_COUNT; vertex++) {
                if (color.matches(instance.getColor(vertex))) return true;
            }
            return false;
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
        TextureAtlasSprite sprite = quad.materialInfo().sprite();
        SpriteContents contents = sprite.contents();
        NativeImage image = ((SpriteContentsAccessor) (Object) contents).shaderlink$image();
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
