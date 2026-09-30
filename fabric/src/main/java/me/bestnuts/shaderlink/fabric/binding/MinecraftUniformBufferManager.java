package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import me.bestnuts.shaderlink.api.uniform.UniformBlockProvider;
import me.bestnuts.shaderlink.api.uniform.UniformRegistry;
import me.bestnuts.shaderlink.common.uniform.EncodedUniformBlock;
import me.bestnuts.shaderlink.common.uniform.UniformBlockEncoder;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

import org.jspecify.annotations.Nullable;

public final class MinecraftUniformBufferManager implements AutoCloseable {

    private final UniformRegistry registry;
    private final UniformBufferResolver nativeResolver;
    private final UniformBlockEncoder encoder;
    private final UniformBufferDevice device;
    private final Map<String, GpuBuffer> customBuffers = new HashMap<>();
    private final Set<String> updatedCustomBlocks = new HashSet<>();

    public MinecraftUniformBufferManager(UniformRegistry registry) {
        this(
                registry,
                new MinecraftUniformBufferResolver(),
                new UniformBlockEncoder(),
                new MinecraftUniformBufferDevice()
        );
    }

    public MinecraftUniformBufferManager(UniformRegistry registry, UniformBufferResolver nativeResolver) {
        this(registry, nativeResolver, new UniformBlockEncoder(), new MinecraftUniformBufferDevice());
    }

    MinecraftUniformBufferManager(
            UniformRegistry registry,
            UniformBufferResolver nativeResolver,
            UniformBlockEncoder encoder,
            UniformBufferDevice device
    ) {
        this.registry = Objects.requireNonNull(registry, "registry");
        this.nativeResolver = Objects.requireNonNull(nativeResolver, "nativeResolver");
        this.encoder = Objects.requireNonNull(encoder, "encoder");
        this.device = Objects.requireNonNull(device, "device");
    }

    public Map<String, GpuBufferSlice> update(List<String> blockNames) {
        List<String> names = List.copyOf(Objects.requireNonNull(blockNames, "blockNames"));
        Map<String, GpuBufferSlice> bindings = new LinkedHashMap<>();
        List<EncodedUniformBlock> customBlocks = new ArrayList<>();
        Set<String> seenNames = new HashSet<>();

        for (String name : names) {
            String blockName = Objects.requireNonNull(name, "uniform block name");
            if (!seenNames.add(blockName)) {
                throw new IllegalArgumentException("Duplicate uniform block binding: " + blockName);
            }

            UniformBlockProvider provider = registry.provider(blockName);
            if (provider != null) {
                GpuBuffer current = customBuffers.get(blockName);
                if (current != null && !current.isClosed() && updatedCustomBlocks.contains(blockName)) {
                    bindings.put(blockName, current.slice());
                    continue;
                }
                customBlocks.add(encoder.encode(provider));
                continue;
            }

            GpuBufferSlice nativeBuffer = nativeResolver.resolve(blockName);
            if (nativeBuffer == null) {
                throw new MissingUniformBlockException(blockName);
            }
            bindings.put(blockName, nativeBuffer);
        }

        if (!customBlocks.isEmpty()) {
            upload(customBlocks, bindings);
        }

        return Map.copyOf(bindings);
    }

    public boolean hasCustomBlock(String name) {
        return registry.provider(Objects.requireNonNull(name, "name")) != null;
    }

    public Map<String, GpuBufferSlice> updateCustom(List<String> blockNames) {
        return update(List.copyOf(Objects.requireNonNull(blockNames, "blockNames")).stream()
                .filter(this::hasCustomBlock)
                .toList());
    }

    public void beginFrame() {
        updatedCustomBlocks.clear();
    }

    private void upload(
            List<EncodedUniformBlock> blocks,
            Map<String, GpuBufferSlice> bindings
    ) {
        List<UniformBufferUpload> uploads = new ArrayList<>(blocks.size());
        List<String> updatedNames = new ArrayList<>(blocks.size());

        for (EncodedUniformBlock block : blocks) {
            String name = block.definition().name();
            GpuBuffer buffer = customBuffers.compute(
                    name,
                    (ignored, current) -> buffer(name, block.layout().size(), current)
            );
            uploads.add(new UniformBufferUpload(buffer, block.data()));
            bindings.put(name, buffer.slice());
            updatedNames.add(name);
        }

        device.upload(List.copyOf(uploads));
        updatedCustomBlocks.addAll(updatedNames);
    }

    private GpuBuffer buffer(String name, int size, @Nullable GpuBuffer current) {
        if (current != null && !current.isClosed() && current.size() == size) {
            return current;
        }
        if (current != null && !current.isClosed()) {
            current.close();
        }
        return device.create(name, size);
    }

    @Override
    public void close() {
        RuntimeException failure = null;

        for (GpuBuffer buffer : customBuffers.values()) {
            try {
                if (!buffer.isClosed()) {
                    buffer.close();
                }
            } catch (RuntimeException exception) {
                if (failure == null) {
                    failure = exception;
                } else {
                    failure.addSuppressed(exception);
                }
            }
        }
        customBuffers.clear();
        updatedCustomBlocks.clear();

        if (failure != null) {
            throw failure;
        }
    }
}
