package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.textures.AddressMode;
import com.mojang.blaze3d.textures.FilterMode;
import com.mojang.blaze3d.textures.GpuSampler;
import com.mojang.blaze3d.textures.GpuTexture;
import com.mojang.blaze3d.textures.GpuTextureView;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.OptionalDouble;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

class MinecraftTextureBindingResolverTest {

    @Test
    void resolvesColorAndOriginalDepthWithDifferentFilters() {
        List<FilterMode> filters = new ArrayList<>();
        TestSampler sampler = new TestSampler();
        MinecraftTextureBindingResolver resolver = new MinecraftTextureBindingResolver(filter -> {
            filters.add(filter);
            return sampler;
        });
        TestTarget colorInput = new TestTarget("color", false);
        TestTarget depthSource = new TestTarget("depth", true);

        TextureBinding color = resolver.resolve("Sampler0", colorInput, depthSource);
        TextureBinding depth = resolver.resolve("DepthSampler", colorInput, depthSource);

        assertSame(colorInput.colorView, color.texture());
        assertSame(depthSource.depthView, depth.texture());
        org.junit.jupiter.api.Assertions.assertEquals(List.of(FilterMode.LINEAR, FilterMode.NEAREST), filters);
    }

    @Test
    void rejectsMissingDepthAndUnknownSampler() {
        MinecraftTextureBindingResolver resolver = new MinecraftTextureBindingResolver(filter -> new TestSampler());
        TestTarget target = new TestTarget("color", false);

        assertThrows(MissingDepthTextureException.class, () -> resolver.resolve("DepthSampler", target, target));
        assertThrows(UnsupportedSamplerException.class, () -> resolver.resolve("Unknown", target, target));
    }

    private static final class TestTarget extends RenderTarget {

        private final TestTexture colorTexture;
        private final GpuTextureView colorView;
        private final GpuTextureView depthView;

        private TestTarget(String name, boolean depth) {
            super(name, depth, GpuFormat.RGBA8_UNORM);
            this.width = 16;
            this.height = 16;
            this.colorTexture = new TestTexture(name + " color", GpuFormat.RGBA8_UNORM);
            this.colorView = new TestView(colorTexture);
            this.depthView = depth ? new TestView(new TestTexture(name + " depth", GpuFormat.D32_FLOAT)) : null;
        }

        @Override
        public GpuTexture getColorTexture() {
            return colorTexture;
        }

        @Override
        public GpuTextureView getColorTextureView() {
            return colorView;
        }

        @Override
        public GpuTextureView getDepthTextureView() {
            return depthView;
        }

        @Override
        public void destroyBuffers() {
        }
    }

    private static final class TestTexture extends GpuTexture {

        private TestTexture(String name, GpuFormat format) {
            super(USAGE_TEXTURE_BINDING, name, format, 16, 16, 1, 1);
        }

        @Override
        public void close() {
        }

        @Override
        public boolean isClosed() {
            return false;
        }
    }

    private static final class TestView extends GpuTextureView {

        private TestView(GpuTexture texture) {
            super(texture, 0, 1);
        }

        @Override
        public void close() {
        }

        @Override
        public boolean isClosed() {
            return false;
        }
    }

    private static final class TestSampler extends GpuSampler {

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
        public void close() {
        }
    }
}
