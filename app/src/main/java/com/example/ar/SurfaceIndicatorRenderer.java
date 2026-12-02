package com.example.ar;

import android.opengl.GLES20;
import android.opengl.Matrix;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Draws a crisp AR surface target ring before placement and a subtle grounding ring under placed molecules.
 */
public final class SurfaceIndicatorRenderer {

    private static final String VERTEX_SHADER =
            "uniform mat4 u_MvpMatrix;\n" +
            "attribute vec3 a_Position;\n" +
            "void main() {\n" +
            "   gl_Position = u_MvpMatrix * vec4(a_Position, 1.0);\n" +
            "}";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "uniform vec4 u_Color;\n" +
            "void main() {\n" +
            "   gl_FragColor = u_Color;\n" +
            "}";

    private static final int SEGMENTS = 48;

    private int program;
    private int mvpUniform;
    private int colorUniform;
    private int positionAttrib;

    private FloatBuffer ringBuffer;
    private FloatBuffer innerDotBuffer;
    private final float[] modelMatrix = new float[16];
    private final float[] mvMatrix = new float[16];
    private final float[] mvpMatrix = new float[16];

    public void createOnGlThread() {
        program = ShaderUtil.createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        mvpUniform = GLES20.glGetUniformLocation(program, "u_MvpMatrix");
        colorUniform = GLES20.glGetUniformLocation(program, "u_Color");
        positionAttrib = GLES20.glGetAttribLocation(program, "a_Position");

        float[] ringVerts = new float[(SEGMENTS + 1) * 2 * 3];
        int idx = 0;
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = 2.0 * Math.PI * i / SEGMENTS;
            float cos = (float) Math.cos(angle);
            float sin = (float) Math.sin(angle);
            ringVerts[idx++] = cos * 0.85f;
            ringVerts[idx++] = 0.002f;
            ringVerts[idx++] = sin * 0.85f;

            ringVerts[idx++] = cos;
            ringVerts[idx++] = 0.002f;
            ringVerts[idx++] = sin;
        }
        ringBuffer = ByteBuffer.allocateDirect(ringVerts.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        ringBuffer.put(ringVerts).position(0);

        float[] dotVerts = new float[(SEGMENTS + 2) * 3];
        int dIdx = 0;
        dotVerts[dIdx++] = 0f;
        dotVerts[dIdx++] = 0.002f;
        dotVerts[dIdx++] = 0f;
        for (int i = 0; i <= SEGMENTS; i++) {
            double angle = 2.0 * Math.PI * i / SEGMENTS;
            dotVerts[dIdx++] = (float) Math.cos(angle) * 0.22f;
            dotVerts[dIdx++] = 0.002f;
            dotVerts[dIdx++] = (float) Math.sin(angle) * 0.22f;
        }
        innerDotBuffer = ByteBuffer.allocateDirect(dotVerts.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
        innerDotBuffer.put(dotVerts).position(0);
    }

    public void drawRing(
            float[] viewMatrix,
            float[] projMatrix,
            float[] anchorMatrix,
            float radius,
            float[] rgba,
            boolean drawCenterDot) {
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);

        Matrix.setIdentityM(modelMatrix, 0);
        Matrix.scaleM(modelMatrix, 0, radius, 1f, radius);
        Matrix.multiplyMM(mvMatrix, 0, anchorMatrix, 0, modelMatrix, 0);
        Matrix.multiplyMM(modelMatrix, 0, viewMatrix, 0, mvMatrix, 0);
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, modelMatrix, 0);

        GLES20.glUseProgram(program);
        GLES20.glUniformMatrix4fv(mvpUniform, 1, false, mvpMatrix, 0);
        GLES20.glUniform4fv(colorUniform, 1, rgba, 0);
        GLES20.glEnableVertexAttribArray(positionAttrib);

        ringBuffer.position(0);
        GLES20.glVertexAttribPointer(positionAttrib, 3, GLES20.GL_FLOAT, false, 0, ringBuffer);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, (SEGMENTS + 1) * 2);

        if (drawCenterDot) {
            innerDotBuffer.position(0);
            GLES20.glVertexAttribPointer(positionAttrib, 3, GLES20.GL_FLOAT, false, 0, innerDotBuffer);
            GLES20.glDrawArrays(GLES20.GL_TRIANGLE_FAN, 0, SEGMENTS + 2);
        }

        GLES20.glDisableVertexAttribArray(positionAttrib);
        GLES20.glDisable(GLES20.GL_BLEND);
    }
}
