package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.platform.NativeImage;
import me.bestnuts.shaderlink.api.pipeline.ItemTextureMarker;
import me.bestnuts.shaderlink.fabric.v1_21.mixin.accessor.LegacySpriteContentsAccessor;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.renderer.texture.SpriteContents;

import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

final class LegacyItemTextureSelector21 {

    private final Map<ItemTextureMarker, Map<BakedQuad, Boolean>> cache = new HashMap<>();

    boolean matches(BakedQuad quad, List<ItemTextureMarker> markers) {
        for (ItemTextureMarker marker : markers) {
            if (cache.computeIfAbsent(marker, ignored -> new IdentityHashMap<>())
                    .computeIfAbsent(quad, bakedQuad -> contains(bakedQuad, marker))) return true;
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
