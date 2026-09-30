package me.bestnuts.shaderlink.fabric.resource;

import net.minecraft.resources.Identifier;

final class PipelineResourcePath {

    static final String DIRECTORY = "shaderlink/pipelines";
    private static final String PREFIX = DIRECTORY + "/";
    private static final String SUFFIX = ".json";

    private PipelineResourcePath() {
    }

    static boolean matches(Identifier resource) {
        String path = resource.getPath();
        return path.startsWith(PREFIX)
                && path.endsWith(SUFFIX)
                && path.length() > PREFIX.length() + SUFFIX.length();
    }

    static String pipelineId(Identifier resource) {
        if (!matches(resource)) {
            throw new IllegalArgumentException("Not a pipeline resource: " + resource);
        }

        String path = resource.getPath();
        String pipelinePath = path.substring(PREFIX.length(), path.length() - SUFFIX.length());
        return resource.getNamespace() + ":" + pipelinePath;
    }
}
