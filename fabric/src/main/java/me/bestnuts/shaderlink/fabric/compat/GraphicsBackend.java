package me.bestnuts.shaderlink.fabric.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.device.GpuDevice;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Locale;
import java.util.Objects;

/**
 * The graphics backend Minecraft chose at startup.
 *
 * <p>Minecraft 26.3 can run on OpenGL or Vulkan. The post-composite replay paths call OpenGL directly,
 * so they are only usable when the device is an OpenGL one. The backend cannot change while the game
 * runs, so the answer is cached once a device exists.
 */
public final class GraphicsBackend {

    private static final Logger LOGGER = LoggerFactory.getLogger(GraphicsBackend.class);

    private static volatile @Nullable Boolean openGl;

    private GraphicsBackend() {
    }

    /**
     * Whether OpenGL calls are valid. Before the device exists nothing is drawn, so this answers
     * {@code false} without caching.
     */
    public static boolean isOpenGl() {
        Boolean current = openGl;
        if (current != null) {
            return current;
        }
        GpuDevice device = RenderSystem.tryGetDevice();
        if (device == null) {
            return false;
        }
        String backend = device.getDeviceInfo().backendName();
        boolean detected = isOpenGlName(backend);
        if (!detected) {
            LOGGER.info(
                    "ShaderLink is running on the {} graphics backend; world item batching and shader pack "
                            + "replay need OpenGL and are disabled",
                    backend
            );
        }
        openGl = detected;
        return detected;
    }

    static boolean isOpenGlName(String backendName) {
        return Objects.requireNonNull(backendName, "backendName").toLowerCase(Locale.ROOT).contains("opengl");
    }
}
