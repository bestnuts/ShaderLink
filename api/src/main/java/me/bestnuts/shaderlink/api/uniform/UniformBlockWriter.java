package me.bestnuts.shaderlink.api.uniform;

public interface UniformBlockWriter {

    void setFloat(String field, float value);

    void setInt(String field, int value);

    void setVec2(String field, float x, float y);

    void setIVec2(String field, int x, int y);

    void setVec3(String field, float x, float y, float z);

    void setIVec3(String field, int x, int y, int z);

    void setVec4(String field, float x, float y, float z, float w);

    void setIVec4(String field, int x, int y, int z, int w);

    void setMat4(String field, float[] columnMajorValues);
}
