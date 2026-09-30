package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTexture;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import me.bestnuts.shaderlink.fabric.GpuTestDoubles;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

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

        private final GpuTexture colorTexture;
        private final GpuTextureView colorView;
        private final GpuTextureView depthView;

        private TestTarget(String name, boolean depth) {
            super(name, GpuFormat.RGBA8_UNORM, depth ? GpuFormat.D32_FLOAT : null);
            this.width = 16;
            this.height = 16;
            this.colorTexture = texture(name + " color", GpuFormat.RGBA8_UNORM);
            this.colorView = new GpuTestDoubles.View(colorTexture);
            this.depthView = depth ? new GpuTestDoubles.View(texture(name + " depth", GpuFormat.D32_FLOAT)) : null;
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

    private static GpuTexture texture(String name, GpuFormat format) {
        return new GpuTestDoubles.Texture(GpuTexture.USAGE_TEXTURE_BINDING, name, format, 16, 16);
    }

    private static final class TestSampler extends GpuTestDoubles.Sampler {
    }
}
