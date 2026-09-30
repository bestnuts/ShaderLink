package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.buffers.GpuBufferSlice;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.rendertype.PreparedRenderType;
import net.minecraft.client.renderer.rendertype.RenderType;

import java.util.List;
import java.util.Objects;

record GeometryReplayState(
        GpuBufferSlice dynamicTransforms,
        GpuBufferSlice projection,
        List<PreparedRenderType.Texture> textures
) {

    GeometryReplayState {
        Objects.requireNonNull(dynamicTransforms, "dynamicTransforms");
        Objects.requireNonNull(projection, "projection");
        textures = List.copyOf(Objects.requireNonNull(textures, "textures"));
    }

    static GeometryReplayState capture(RenderType renderType) {
        PreparedRenderType prepared = Objects.requireNonNull(renderType, "renderType").prepare();
        return new GeometryReplayState(
                prepared.dynamicTransforms(),
                RenderSystem.getProjectionMatrixBuffer(),
                prepared.textures()
        );
    }
}
