package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.buffers.GpuBuffer;

import java.util.List;

interface UniformBufferDevice {

    GpuBuffer create(String name, int size);

    void upload(List<UniformBufferUpload> uploads);
}
