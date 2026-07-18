package me.bestnuts.shaderlink.common.shader;

import java.io.IOException;

public final class ShaderImportException extends IOException {

    public ShaderImportException(String message) {
        super(message);
    }

    public ShaderImportException(String message, Throwable cause) {
        super(message, cause);
    }
}
