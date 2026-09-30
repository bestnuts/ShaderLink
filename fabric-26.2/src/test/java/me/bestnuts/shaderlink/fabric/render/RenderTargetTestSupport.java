package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.GpuTexture;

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
        private final TestTexture texture;
        private int destroyCount;

        private TestRenderTarget(String name, int width, int height, GpuFormat format) {
            super(name, false, format);
            this.name = Objects.requireNonNull(name, "name");
            this.width = width;
            this.height = height;
            this.texture = new TestTexture(name, width, height, format);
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

    private static final class TestTexture extends GpuTexture {

        private boolean closed;

        private TestTexture(String name, int width, int height, GpuFormat format) {
            super(
                    USAGE_COPY_DST | USAGE_COPY_SRC | USAGE_TEXTURE_BINDING | USAGE_RENDER_ATTACHMENT,
                    name,
                    format,
                    width,
                    height,
                    1,
                    1
            );
        }

        @Override
        public void close() {
            closed = true;
        }

        @Override
        public boolean isClosed() {
            return closed;
        }
    }
}
