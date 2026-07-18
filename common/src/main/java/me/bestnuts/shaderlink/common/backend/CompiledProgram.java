package me.bestnuts.shaderlink.common.backend;

public interface CompiledProgram extends AutoCloseable {

    boolean isValid();

    @Override
    void close();
}
