package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.blaze3d.buffers.GpuBuffer;
import com.mojang.blaze3d.systems.CommandEncoder;
import com.mojang.blaze3d.systems.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;

import java.util.List;

final class MinecraftUniformBufferDevice implements UniformBufferDevice {

    @Override
    public GpuBuffer create(String name, int size) {
        RenderSystem.assertOnRenderThread();
        return RenderSystem.getDevice().createBuffer(
                () -> "ShaderLink uniform " + name,
                GpuBuffer.USAGE_UNIFORM | GpuBuffer.USAGE_COPY_DST,
                size
        );
    }

    @Override
    public void upload(List<UniformBufferUpload> uploads) {
        if (uploads.isEmpty()) {
            return;
        }

        RenderSystem.assertOnRenderThread();
        GpuDevice device = RenderSystem.getDevice();
        CommandEncoder commandEncoder = device.createCommandEncoder();
        uploads.forEach(upload -> commandEncoder.writeToBuffer(upload.buffer().slice(), upload.data()));
        commandEncoder.submit();
    }
}
