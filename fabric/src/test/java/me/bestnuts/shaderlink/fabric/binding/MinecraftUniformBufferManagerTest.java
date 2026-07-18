package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.buffers.GpuBufferSlice;
import me.bestnuts.shaderlink.api.uniform.UniformBlockDefinition;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformBlockWriter;
import me.bestnuts.shaderlink.api.uniform.UniformField;
import me.bestnuts.shaderlink.api.uniform.UniformFieldType;
import me.bestnuts.shaderlink.common.uniform.UniformBlockEncoder;
import me.bestnuts.shaderlink.common.uniform.UniformRegistryImpl;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinecraftUniformBufferManagerTest {

    @Test
    void uploadsCustomProviderAndReusesMatchingBuffer() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        registry.register(provider("Custom", 4.0F));
        TestDevice device = new TestDevice();
        MinecraftUniformBufferManager manager = manager(registry, name -> null, device);

        Map<String, GpuBufferSlice> first = manager.update(List.of("Custom"));
        Map<String, GpuBufferSlice> second = manager.update(List.of("Custom"));
        manager.beginFrame();
        Map<String, GpuBufferSlice> third = manager.update(List.of("Custom"));

        assertEquals(1, device.created.size());
        assertEquals(2, device.uploads.size());
        assertSame(first.get("Custom").buffer(), second.get("Custom").buffer());
        assertSame(first.get("Custom").buffer(), third.get("Custom").buffer());
        assertEquals(4.0F, device.uploads.getFirst().data().order(java.nio.ByteOrder.nativeOrder()).getFloat(0));

        manager.close();

        assertTrue(device.created.getFirst().isClosed());
    }

    @Test
    void prefersRegisteredProviderOverNativeBinding() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        registry.register(provider("Globals", 2.0F));
        AtomicInteger nativeResolutions = new AtomicInteger();
        TestDevice device = new TestDevice();
        MinecraftUniformBufferManager manager = manager(registry, name -> {
            nativeResolutions.incrementAndGet();
            return new TestBuffer(16).slice();
        }, device);

        manager.update(List.of("Globals"));

        assertEquals(0, nativeResolutions.get());
        assertEquals(1, device.created.size());
    }

    @Test
    void usesNativeBindingsAndRejectsMissingOrDuplicateNames() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        TestBuffer nativeBuffer = new TestBuffer(16);
        MinecraftUniformBufferManager manager = manager(
                registry,
                name -> name.equals("Globals") ? nativeBuffer.slice() : null,
                new TestDevice()
        );

        assertSame(nativeBuffer, manager.update(List.of("Globals")).get("Globals").buffer());
        assertThrows(MissingUniformBlockException.class, () -> manager.update(List.of("Unknown")));
        assertThrows(IllegalArgumentException.class, () -> manager.update(List.of("Globals", "Globals")));
    }

    @Test
    void retriesCustomUploadAfterDeviceFailure() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        registry.register(provider("Custom", 8.0F));
        TestDevice device = new TestDevice();
        device.failNextUpload = true;
        MinecraftUniformBufferManager manager = manager(registry, name -> null, device);

        assertThrows(IllegalStateException.class, () -> manager.update(List.of("Custom")));

        manager.update(List.of("Custom"));

        assertEquals(1, device.created.size());
        assertEquals(1, device.uploads.size());
        assertFalse(device.created.getFirst().isClosed());
    }

    @Test
    void updatesOnlyRegisteredCustomBlocksForGeometry() {
        UniformRegistryImpl registry = new UniformRegistryImpl();
        registry.register(provider("ShaderLinkWorld", 12.0F));
        AtomicInteger nativeResolutions = new AtomicInteger();
        TestDevice device = new TestDevice();
        MinecraftUniformBufferManager manager = manager(registry, name -> {
            nativeResolutions.incrementAndGet();
            return null;
        }, device);

        Map<String, GpuBufferSlice> bindings = manager.updateCustom(List.of(
                "Globals",
                "ShaderLinkWorld"
        ));

        assertEquals(List.of("ShaderLinkWorld"), bindings.keySet().stream().toList());
        assertEquals(0, nativeResolutions.get());
        assertTrue(manager.hasCustomBlock("ShaderLinkWorld"));
        assertFalse(manager.hasCustomBlock("Globals"));
    }

    private MinecraftUniformBufferManager manager(
            UniformRegistryImpl registry,
            UniformBufferResolver resolver,
            UniformBufferDevice device
    ) {
        return new MinecraftUniformBufferManager(
                registry,
                resolver,
                new UniformBlockEncoder(),
                device
        );
    }

    private UniformBlockProvider provider(String name, float value) {
        UniformBlockDefinition definition = UniformBlockDefinition.of(
                name,
                new UniformField("Value", UniformFieldType.FLOAT)
        );
        return new UniformBlockProvider() {
            @Override
            public UniformBlockDefinition definition() {
                return definition;
            }

            @Override
            public void write(UniformBlockWriter writer) {
                writer.setFloat("Value", value);
            }
        };
    }

    private static final class TestDevice implements UniformBufferDevice {

        private final List<TestBuffer> created = new ArrayList<>();
        private final List<UniformBufferUpload> uploads = new ArrayList<>();
        private boolean failNextUpload;

        @Override
        public GpuBuffer create(String name, int size) {
            TestBuffer buffer = new TestBuffer(size);
            created.add(buffer);
            return buffer;
        }

        @Override
        public void upload(List<UniformBufferUpload> uploads) {
            if (failNextUpload) {
                failNextUpload = false;
                throw new IllegalStateException("upload failed");
            }
            this.uploads.addAll(uploads);
        }
    }

    private static final class TestBuffer extends GpuBuffer {

        private boolean closed;

        private TestBuffer(long size) {
            super(USAGE_UNIFORM | USAGE_COPY_DST, size);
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
        public GpuBufferSlice.MappedView map(
                long offset,
                long length,
                boolean read,
                boolean write
        ) {
            throw new UnsupportedOperationException();
        }
    }
}
