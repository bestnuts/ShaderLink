package me.bestnuts.shaderlink.fabric.binding;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.commands.RenderPass;
import org.jspecify.annotations.Nullable;

import java.util.Objects;

public final class ShaderLinkGeometryUniformBridge {

    private static volatile @Nullable MinecraftGeometryUniformBindings bindings;

    private ShaderLinkGeometryUniformBridge() {
    }

    public static synchronized void install(MinecraftGeometryUniformBindings geometryBindings) {
        if (bindings != null) {
            throw new IllegalStateException("ShaderLink geometry uniform bridge is already installed");
        }
        bindings = Objects.requireNonNull(geometryBindings, "geometryBindings");
    }

    public static void beginFrame() {
        MinecraftGeometryUniformBindings current = bindings;
        if (current != null) {
            current.beginFrame();
        }
    }

    public static void bind(RenderPass pass, RenderPipeline pipeline) {
        MinecraftGeometryUniformBindings current = bindings;
        if (current != null) {
            current.bind(pass, pipeline);
        }
    }

    public static synchronized void uninstall(MinecraftGeometryUniformBindings geometryBindings) {
        if (bindings == geometryBindings) {
            bindings = null;
            geometryBindings.clear();
        }
    }
}
