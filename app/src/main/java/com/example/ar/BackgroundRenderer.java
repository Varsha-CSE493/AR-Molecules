package com.example.ar;

import android.opengl.GLES11Ext;
import android.opengl.GLES20;
import com.google.ar.core.Coordinates2d;
import com.google.ar.core.Frame;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * Renders either the live ARCore camera texture or a clean dark-lab gradient in 3D Lab fallback mode.
 */
public final class BackgroundRenderer {

    private static final String AR_VERTEX_SHADER =
            "attribute vec4 a_Position;\n" +
            "attribute vec2 a_TexCoord;\n" +
            "varying vec2 v_TexCoord;\n" +
            "void main() {\n" +
            "   gl_Position = a_Position;\n" +
            "   v_TexCoord = a_TexCoord;\n" +
            "}";

    private static final String AR_FRAGMENT_SHADER =
            "#extension GL_OES_EGL_image_external : require\n" +
            "precision mediump float;\n" +
            "varying vec2 v_TexCoord;\n" +
            "uniform samplerExternalOES sTexture;\n" +
            "void main() {\n" +
            "   gl_FragColor = texture2D(sTexture, v_TexCoord);\n" +
            "}";

    private static final String FALLBACK_VERTEX_SHADER =
            "attribute vec4 a_Position;\n" +
            "varying vec2 v_Uv;\n" +
            "void main() {\n" +
            "   gl_Position = a_Position;\n" +
            "   v_Uv = a_Position.xy * 0.5 + 0.5;\n" +
            "}";

    private static final String FALLBACK_FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "varying vec2 v_Uv;\n" +
            "void main() {\n" +
            "   float dist = distance(v_Uv, vec2(0.5, 0.55));\n" +
            "   vec3 center = vec3(0.09, 0.16, 0.27);\n" +
            "   vec3 edge = vec3(0.04, 0.06, 0.11);\n" +
            "   vec3 color = mix(center, edge, smoothstep(0.0, 0.85, dist));\n" +
            "   gl_FragColor = vec4(color, 1.0);\n" +
            "}";

    private static final float[] QUAD_COORDS = new float[]{
            -1.0f, -1.0f,
            -1.0f, +1.0f,
            +1.0f, -1.0f,
            +1.0f, +1.0f,
    };

    private final FloatBuffer quadCoords;
    private final FloatBuffer quadTexCoords;

    private int cameraTextureId = -1;
    private int arProgram;
    private int arPositionAttrib;
    private int arTexCoordAttrib;
    private int arTextureUniform;

    private int fallbackProgram;
    private int fallbackPositionAttrib;

    public BackgroundRenderer() {
        ByteBuffer bbCoords = ByteBuffer.allocateDirect(QUAD_COORDS.length * 4);
        bbCoords.order(ByteOrder.nativeOrder());
        quadCoords = bbCoords.asFloatBuffer();
        quadCoords.put(QUAD_COORDS);
        quadCoords.position(0);

        ByteBuffer bbTex = ByteBuffer.allocateDirect(QUAD_COORDS.length * 4);
        bbTex.order(ByteOrder.nativeOrder());
        quadTexCoords = bbTex.asFloatBuffer();
        quadTexCoords.put(new float[]{0f, 1f, 0f, 0f, 1f, 1f, 1f, 0f});
        quadTexCoords.position(0);
    }

    public void createOnGlThread() {
        int[] textures = new int[1];
        GLES20.glGenTextures(1, textures, 0);
        cameraTextureId = textures[0];
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_S, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_WRAP_T, GLES20.GL_CLAMP_TO_EDGE);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MIN_FILTER, GLES20.GL_LINEAR);
        GLES20.glTexParameteri(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, GLES20.GL_TEXTURE_MAG_FILTER, GLES20.GL_LINEAR);

        arProgram = ShaderUtil.createProgram(AR_VERTEX_SHADER, AR_FRAGMENT_SHADER);
        arPositionAttrib = GLES20.glGetAttribLocation(arProgram, "a_Position");
        arTexCoordAttrib = GLES20.glGetAttribLocation(arProgram, "a_TexCoord");
        arTextureUniform = GLES20.glGetUniformLocation(arProgram, "sTexture");

        fallbackProgram = ShaderUtil.createProgram(FALLBACK_VERTEX_SHADER, FALLBACK_FRAGMENT_SHADER);
        fallbackPositionAttrib = GLES20.glGetAttribLocation(fallbackProgram, "a_Position");
    }

    public int getTextureId() {
        return cameraTextureId;
    }

    public void drawArCamera(Frame frame) {
        if (frame.hasDisplayGeometryChanged()) {
            quadCoords.position(0);
            quadTexCoords.position(0);
            frame.transformCoordinates2d(
                    Coordinates2d.OPENGL_NORMALIZED_DEVICE_COORDINATES,
                    quadCoords,
                    Coordinates2d.TEXTURE_NORMALIZED,
                    quadTexCoords);
        }

        if (frame.getTimestamp() == 0) {
            return;
        }

        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);

        GLES20.glUseProgram(arProgram);
        GLES20.glActiveTexture(GLES20.GL_TEXTURE0);
        GLES20.glBindTexture(GLES11Ext.GL_TEXTURE_EXTERNAL_OES, cameraTextureId);
        GLES20.glUniform1i(arTextureUniform, 0);

        quadCoords.position(0);
        GLES20.glVertexAttribPointer(arPositionAttrib, 2, GLES20.GL_FLOAT, false, 0, quadCoords);
        GLES20.glEnableVertexAttribArray(arPositionAttrib);

        quadTexCoords.position(0);
        GLES20.glVertexAttribPointer(arTexCoordAttrib, 2, GLES20.GL_FLOAT, false, 0, quadTexCoords);
        GLES20.glEnableVertexAttribArray(arTexCoordAttrib);

        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);

        GLES20.glDisableVertexAttribArray(arPositionAttrib);
        GLES20.glDisableVertexAttribArray(arTexCoordAttrib);

        GLES20.glDepthMask(true);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
    }

    public void drawLabBackground() {
        GLES20.glDisable(GLES20.GL_DEPTH_TEST);
        GLES20.glDepthMask(false);

        GLES20.glUseProgram(fallbackProgram);
        quadCoords.position(0);
        GLES20.glVertexAttribPointer(fallbackPositionAttrib, 2, GLES20.GL_FLOAT, false, 0, quadCoords);
        GLES20.glEnableVertexAttribArray(fallbackPositionAttrib);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLE_STRIP, 0, 4);
        GLES20.glDisableVertexAttribArray(fallbackPositionAttrib);

        GLES20.glDepthMask(true);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
    }
}
