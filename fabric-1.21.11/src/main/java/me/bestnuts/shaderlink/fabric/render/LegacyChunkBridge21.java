package me.bestnuts.shaderlink.fabric.render;

import com.mojang.blaze3d.systems.RenderPass;
import com.mojang.blaze3d.textures.GpuSampler;
import net.minecraft.client.renderer.chunk.ChunkSectionLayerGroup;
import net.minecraft.client.renderer.chunk.ChunkSectionsToRender;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class LegacyChunkBridge21 {

    private static volatile @Nullable LegacyChunkPipeline21 renderer;

    private LegacyChunkBridge21() {
    }

    public static synchronized void install(LegacyChunkPipeline21 value) {
        if (renderer != null) throw new IllegalStateException("Legacy chunk bridge is already installed");
        renderer = Objects.requireNonNull(value, "renderer");
    }

    public static void render(ChunkSectionsToRender sections, ChunkSectionLayerGroup group, GpuSampler sampler, RenderPass commands) {
        LegacyChunkPipeline21 current = renderer;
        if (current != null) current.render(sections, group, sampler, commands);
    }

    public static synchronized void uninstall(LegacyChunkPipeline21 value) {
        if (renderer == value) renderer = null;
    }
}
