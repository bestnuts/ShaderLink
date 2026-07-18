package me.bestnuts.shaderlink.fabric.compat;

import net.irisshaders.iris.api.v0.IrisApi;

final class IrisShaderPackState implements ShaderPackState {

    @Override
    public boolean active() {
        return IrisApi.getInstance().isShaderPackInUse();
    }
}
