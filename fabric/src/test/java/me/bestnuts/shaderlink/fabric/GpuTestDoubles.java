package me.bestnuts.shaderlink.fabric;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuSampler;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;

import java.util.Objects;
import java.util.OptionalDouble;

/** In-memory stand-ins for the GPU resource interfaces, for tests that never reach a device. */
public final class GpuTestDoubles {

    private GpuTestDoubles() {
    }

    public static class Texture implements GpuTexture {

        private final int usage;
        private final String label;
        private final GpuFormat format;
        private final int width;
        private final int height;
        private boolean closed;

        public Texture(int usage, String label, GpuFormat format, int width, int height) {
            this.usage = usage;
            this.label = Objects.requireNonNull(label, "label");
            this.format = Objects.requireNonNull(format, "format");
            this.width = width;
            this.height = height;
        }

        @Override
        public int getWidth(int mipLevel) {
            return Math.max(1, width >> mipLevel);
        }

        @Override
        public int getHeight(int mipLevel) {
            return Math.max(1, height >> mipLevel);
        }

        @Override
        public int getDepthOrLayers() {
            return 1;
        }

        @Override
        public int getMipLevels() {
            return 1;
        }

        @Override
        public GpuFormat getFormat() {
            return format;
        }

        @Override
        public int usage() {
            return usage;
        }

        @Override
        public String getLabel() {
            return label;
        }

        @Override
        public boolean isClosed() {
            return closed;
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    public static class View implements GpuTextureView {

        private final GpuTexture texture;
        private boolean closed;

        public View(GpuTexture texture) {
            this.texture = Objects.requireNonNull(texture, "texture");
        }

        @Override
        public GpuTexture texture() {
            return texture;
        }

        @Override
        public int baseMipLevel() {
            return 0;
        }

        @Override
        public int mipLevels() {
            return 1;
        }

        @Override
        public int getWidth(int mipLevel) {
            return texture.getWidth(mipLevel);
        }

        @Override
        public int getHeight(int mipLevel) {
            return texture.getHeight(mipLevel);
        }

        @Override
        public boolean isClosed() {
            return closed;
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    public static class Sampler implements GpuSampler {

        private boolean closed;

        @Override
        public AddressMode getAddressModeU() {
            return AddressMode.CLAMP_TO_EDGE;
        }

        @Override
        public AddressMode getAddressModeV() {
            return AddressMode.CLAMP_TO_EDGE;
        }

        @Override
        public FilterMode getMinFilter() {
            return FilterMode.NEAREST;
        }

        @Override
        public FilterMode getMagFilter() {
            return FilterMode.NEAREST;
        }

        @Override
        public int getMaxAnisotropy() {
            return 1;
        }

        @Override
        public OptionalDouble getMaxLod() {
            return OptionalDouble.empty();
        }

        @Override
        public boolean isClosed() {
            return closed;
        }

        @Override
        public void close() {
            closed = true;
        }
    }

    public static class Buffer implements GpuBuffer {

        private final int usage;
        private final long size;
        private boolean closed;

        public Buffer(int usage, long size) {
            this.usage = usage;
            this.size = size;
        }

        @Override
        public long size() {
            return size;
        }

        @Override
        public int usage() {
            return usage;
        }

        @Override
        public boolean isClosed() {
            return closed;
        }

        @Override
        public void close() {
            closed = true;
        }

        @Override
        public GpuBufferSlice.MappedView map(long offset, long length, boolean read, boolean write) {
            throw new UnsupportedOperationException();
        }
    }
}
