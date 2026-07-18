package me.bestnuts.shaderlink.api.render;

public interface RenderScheduler {

    void enqueue(RenderRequest request);
}
