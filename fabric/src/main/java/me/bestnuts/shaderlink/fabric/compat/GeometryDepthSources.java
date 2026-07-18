package me.bestnuts.shaderlink.fabric.compat;

import me.bestnuts.shaderlink.fabric.render.GeometryDepthSource;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class GeometryDepthSources {

    private static final Logger LOGGER = LoggerFactory.getLogger(GeometryDepthSources.class);

    private GeometryDepthSources() {
    }

    public static GeometryDepthSource detect(ShaderPackState shaderPackState) {
        if (!FabricLoader.getInstance().isModLoaded("iris")) {
            return GeometryDepthSource.unavailable();
        }
        try {
            return new IrisGeometryDepthSource(shaderPackState);
        } catch (ReflectiveOperationException | LinkageError exception) {
            LOGGER.error("ShaderLink Iris depth access is unavailable", exception);
            return GeometryDepthSource.unavailable();
        }
    }
}
