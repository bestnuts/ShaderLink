package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.GpuTexture;
import me.bestnuts.shaderlink.fabric.GpuTestDoubles;

import java.util.Objects;

final class RenderTargetTestSupport {

    private RenderTargetTestSupport() {
    }

    static TestRenderTarget target(String name, int width, int height) {
        return target(name, width, height, GpuFormat.RGBA8_UNORM);
    }

    static TestRenderTarget target(String name, int width, int height, GpuFormat format) {
        return new TestRenderTarget(name, width, height, format);
    }

    static final class TestRenderTarget extends RenderTarget {

        private final String name;
        private final GpuTexture texture;
        private int destroyCount;

        private TestRenderTarget(String name, int width, int height, GpuFormat format) {
            super(name, format, null);
            this.name = Objects.requireNonNull(name, "name");
            this.width = width;
            this.height = height;
            this.texture = new GpuTestDoubles.Texture(
                    GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_COPY_SRC
                            | GpuTexture.USAGE_TEXTURE_BINDING | GpuTexture.USAGE_RENDER_ATTACHMENT,
                    name,
                    format,
                    width,
                    height
            );
        }

        String name() {
            return name;
        }

        int destroyCount() {
            return destroyCount;
        }

        @Override
        public GpuTexture getColorTexture() {
            return texture;
        }

        @Override
        public void destroyBuffers() {
            destroyCount++;
            texture.close();
        }
    }
}
