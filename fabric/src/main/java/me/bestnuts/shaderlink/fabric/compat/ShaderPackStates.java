package me.bestnuts.shaderlink.fabric.compat;

import net.fabricmc.loader.api.FabricLoader;

public final class ShaderPackStates {

    private static final ShaderPackState INACTIVE = () -> false;

    private ShaderPackStates() {
    }

    public static ShaderPackState detect() {
        return FabricLoader.getInstance().isModLoaded("iris")
                ? new IrisShaderPackState()
                : INACTIVE;
    }
}
