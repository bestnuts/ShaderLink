package me.bestnuts.shaderlink.fabric.render;

import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import com.mojang.renderpearl.api.vertex.VertexFormatElement;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.Objects;

final class OpenGlVertexFormat {

    private OpenGlVertexFormat() {
    }

    static int bind(int program, VertexFormat format) {
        VertexFormat vertexFormat = Objects.requireNonNull(format, "format");
        int highestLocation = -1;
        for (VertexFormatElement element : vertexFormat.getElements()) {
            int location = GL20.glGetAttribLocation(program, element.name());
            if (location < 0) {
                continue;
            }
            GpuFormat gpuFormat = element.format();
            GL20.glEnableVertexAttribArray(location);
            if (integerAttribute(element.name(), gpuFormat)) {
                GL30.glVertexAttribIPointer(
                        location,
                        gpuFormat.componentCount(),
                        componentType(gpuFormat.componentType()),
                        vertexFormat.getVertexSize(),
                        element.offset()
                );
            } else {
                GL20.glVertexAttribPointer(
                        location,
                        gpuFormat.componentCount(),
                        componentType(gpuFormat.componentType()),
                        normalized(gpuFormat.componentType()),
                        vertexFormat.getVertexSize(),
                        element.offset()
                );
            }
            highestLocation = Math.max(highestLocation, location);
        }
        return highestLocation;
    }

    static void disableThrough(int highestLocation) {
        for (int location = 0; location <= highestLocation; location++) {
            GL20.glDisableVertexAttribArray(location);
        }
    }

    private static boolean integerAttribute(String name, GpuFormat format) {
        if (!name.equals("UV1") && !name.equals("UV2")) {
            return false;
        }
        return switch (format.componentType()) {
            case UINT_8, SINT_8, UINT_16, SINT_16, UINT_32, SINT_32 -> true;
            default -> false;
        };
    }

    private static boolean normalized(GpuFormat.ComponentType componentType) {
        return switch (componentType) {
            case UNORM_8, SNORM_8, UNORM_16, SNORM_16 -> true;
            default -> false;
        };
    }

    private static int componentType(GpuFormat.ComponentType componentType) {
        return switch (componentType) {
            case UNORM_8, UINT_8 -> GL11.GL_UNSIGNED_BYTE;
            case SNORM_8, SINT_8 -> GL11.GL_BYTE;
            case UNORM_16, UINT_16 -> GL11.GL_UNSIGNED_SHORT;
            case SNORM_16, SINT_16 -> GL11.GL_SHORT;
            case UINT_32 -> GL11.GL_UNSIGNED_INT;
            case SINT_32 -> GL11.GL_INT;
            case FLOAT_16 -> GL30.GL_HALF_FLOAT;
            case FLOAT_32 -> GL11.GL_FLOAT;
            default -> throw new IllegalArgumentException("Unsupported vertex component type: " + componentType);
        };
    }
}
