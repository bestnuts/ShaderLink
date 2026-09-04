package me.bestnuts.shaderlink.fabric.render;

import org.junit.jupiter.api.Test;
import java.nio.IntBuffer;
import static org.junit.jupiter.api.Assertions.assertArrayEquals;

class LineReplayIndicesTest {

    @Test
    void preservesLineStripWindingAndQuadIndices() {
        IntBuffer lines = IntBuffer.allocate(12);
        OpenGlGeometryReplayDevice.writeIndices(lines, 8, true);
        assertArrayEquals(new int[]{0, 1, 2, 3, 2, 1, 4, 5, 6, 7, 6, 5}, lines.array());
        IntBuffer quads = IntBuffer.allocate(6);
        OpenGlGeometryReplayDevice.writeIndices(quads, 4, false);
        assertArrayEquals(new int[]{0, 1, 2, 2, 3, 0}, quads.array());
    }
}
