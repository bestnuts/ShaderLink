package me.bestnuts.shaderlink.fabric.compat;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import org.jspecify.annotations.Nullable;

import java.lang.reflect.Field;
import java.util.Objects;
import java.util.function.Supplier;

public final class IrisPipelineBypass21 {

    private static final @Nullable Field BYPASS = bypassField();

    private IrisPipelineBypass21() {
    }

    public static <T> T call(RenderPipeline pipeline, Supplier<T> action) {
        RenderPipeline renderPipeline = Objects.requireNonNull(pipeline, "pipeline");
        Supplier<T> operation = Objects.requireNonNull(action, "action");
        if (BYPASS == null || !renderPipeline.getLocation().getNamespace().equals("shaderlink")) return operation.get();
        boolean previous = get();
        set(true);
        try {
            return operation.get();
        } finally {
            set(previous);
        }
    }

    public static void run(RenderPipeline pipeline, Runnable action) {
        call(pipeline, () -> {
            action.run();
            return null;
        });
    }

    private static @Nullable Field bypassField() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) return null;
        try {
            return Class.forName("net.irisshaders.iris.vertices.ImmediateState").getField("bypass");
        } catch (ClassNotFoundException | NoSuchFieldException exception) {
            return null;
        }
    }

    private static boolean get() {
        try {
            return BYPASS != null && BYPASS.getBoolean(null);
        } catch (IllegalAccessException exception) {
            return false;
        }
    }

    private static void set(boolean value) {
        try {
            if (BYPASS != null) BYPASS.setBoolean(null, value);
        } catch (IllegalAccessException ignored) {
        }
    }
}
