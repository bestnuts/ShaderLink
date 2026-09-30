package me.bestnuts.shaderlink.fabric.compat;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

final class IrisShaderPackState implements ShaderPackState {

    private final Object api;
    private final Method isShaderPackInUse;
    private final Method isRenderingShadowPass;

    IrisShaderPackState() {
        try {
            Class<?> apiType = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = apiType.getMethod("getInstance").invoke(null);
            isShaderPackInUse = apiType.getMethod("isShaderPackInUse");
            isRenderingShadowPass = apiType.getMethod("isRenderingShadowPass");
        } catch (ClassNotFoundException | NoSuchMethodException | IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unsupported Iris API", exception);
        }
    }

    @Override
    public boolean active() {
        return invoke(isShaderPackInUse, "shader pack state");
    }

    @Override
    public boolean renderingShadowPass() {
        return invoke(isRenderingShadowPass, "shadow pass state");
    }

    private boolean invoke(Method method, String state) {
        try {
            return (boolean) method.invoke(api);
        } catch (IllegalAccessException | InvocationTargetException exception) {
            throw new IllegalStateException("Unable to query Iris " + state, exception);
        }
    }
}
