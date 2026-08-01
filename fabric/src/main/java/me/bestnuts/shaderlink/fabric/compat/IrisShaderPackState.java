package me.bestnuts.shaderlink.fabric.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

final class IrisShaderPackState implements ShaderPackState {

    private final Object api;
    private final Method isShaderPackInUse;

    IrisShaderPackState() {
        try {
            Class<?> apiType = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = apiType.getMethod("getInstance").invoke(null);
            isShaderPackInUse = apiType.getMethod("isShaderPackInUse");
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unsupported Iris API", exception);
        }
    }

    @Override
    public boolean active() {
        try {
            return (boolean) isShaderPackInUse.invoke(api);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unable to query Iris shader pack state", exception);
        }
    }
}
