package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.blaze3d.systems.RenderSystem;

import java.util.List;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

final class MinecraftUniformBufferDevice implements UniformBufferDevice {

    private static final Method SUBMIT = submitMethod();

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
        submit(commandEncoder);
    }

    private static Method submitMethod() {
        try {
            return CommandEncoder.class.getMethod("submit");
        } catch (NoSuchMethodException exception) {
            return null;
        }
    }

    private static void submit(CommandEncoder commandEncoder) {
        if (SUBMIT == null) {
            return;
        }
        try {
            SUBMIT.invoke(commandEncoder);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unable to submit uniform uploads", exception);
        }
    }
}
