package me.bestnuts.shaderlink.fabric.compat;

import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.renderer.RenderPipelines;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.lang.reflect.Field;
import java.util.Map;

/**
 * Fills pipelines Iris does not map to a shader pack program.
 *
 * <p>Iris 1.11.7 has no program for {@code TEXT_GRAYSCALE_POLYGON_OFFSET}, which grayscale (TTF) glyphs
 * use on signs and other text drawn onto surfaces, and logs "Missing program" instead of drawing them
 * with the pack. The plain grayscale text program is the closest match, so it is copied over. A mapping
 * Iris already has is left alone.
 */
public final class IrisPipelineFixes {

    private static final Logger LOGGER = LoggerFactory.getLogger(IrisPipelineFixes.class);

    private IrisPipelineFixes() {
    }

    public static void apply() {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return;
        }
        try {
            Class<?> pipelines = Class.forName("net.irisshaders.iris.pipeline.IrisPipelines");
            Field mapField = pipelines.getDeclaredField("coreShaderMap");
            mapField.setAccessible(true);
            Map<?, ?> programs = (Map<?, ?>) mapField.get(null);
            copyIfMissing(pipelines, programs, RenderPipelines.TEXT_GRAYSCALE, RenderPipelines.TEXT_GRAYSCALE_POLYGON_OFFSET);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException exception) {
            LOGGER.warn("ShaderLink could not add missing Iris text pipelines", exception);
        }
    }

    private static void copyIfMissing(
            Class<?> pipelines,
            Map<?, ?> programs,
            RenderPipeline from,
            RenderPipeline to
    ) throws ReflectiveOperationException {
        if (programs.containsKey(to) || !programs.containsKey(from)) {
            return;
        }
        pipelines.getMethod("copyPipeline", RenderPipeline.class, RenderPipeline.class).invoke(null, from, to);
        LOGGER.info("ShaderLink mapped Iris program for {} from {}", to.getLocation(), from.getLocation());
    }
}
