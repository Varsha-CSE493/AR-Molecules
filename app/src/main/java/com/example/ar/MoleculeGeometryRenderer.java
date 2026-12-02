package com.example.ar;

import android.opengl.GLES20;
import android.opengl.Matrix;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.nio.ShortBuffer;

/**
 * Shared Blinn-Phong OpenGL ES 2.0 shader and procedural 3D Sphere + Cylinder meshes
 * for rendering high-contrast atoms and covalent single/double/triple bonds.
 */
public final class MoleculeGeometryRenderer {

    private static final String VERTEX_SHADER =
            "uniform mat4 u_MvpMatrix;\n" +
            "uniform mat4 u_ModelViewMatrix;\n" +
            "attribute vec3 a_Position;\n" +
            "attribute vec3 a_Normal;\n" +
            "varying vec3 v_ViewNormal;\n" +
            "varying vec3 v_ViewPos;\n" +
            "void main() {\n" +
            "   vec4 pos4 = vec4(a_Position, 1.0);\n" +
            "   v_ViewPos = (u_ModelViewMatrix * pos4).xyz;\n" +
            "   v_ViewNormal = normalize((u_ModelViewMatrix * vec4(a_Normal, 0.0)).xyz);\n" +
            "   gl_Position = u_MvpMatrix * pos4;\n" +
            "}";

    private static final String FRAGMENT_SHADER =
            "precision mediump float;\n" +
            "uniform vec4 u_Color;\n" +
            "uniform float u_Ambient;\n" +
            "uniform float u_Shininess;\n" +
            "varying vec3 v_ViewNormal;\n" +
            "varying vec3 v_ViewPos;\n" +
            "void main() {\n" +
            "   vec3 N = normalize(v_ViewNormal);\n" +
            "   vec3 V = normalize(-v_ViewPos);\n" +
            "   vec3 L1 = normalize(vec3(0.45, 0.80, 0.60));\n" +
            "   vec3 L2 = normalize(vec3(-0.60, -0.35, 0.45));\n" +
            "   float diff1 = max(dot(N, L1), 0.0);\n" +
            "   float diff2 = max(dot(N, L2), 0.0) * 0.35;\n" +
            "   vec3 H = normalize(L1 + V);\n" +
            "   float spec = pow(max(dot(N, H), 0.0), u_Shininess) * 0.48;\n" +
            "   float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.18;\n" +
            "   vec3 lit = u_Color.rgb * (u_Ambient + diff1 * 0.78 + diff2) + vec3(spec + rim);\n" +
            "   gl_FragColor = vec4(clamp(lit, 0.0, 1.0), u_Color.a);\n" +
            "}";

    private int program;
    private int mvpMatrixUniform;
    private int modelViewMatrixUniform;
    private int colorUniform;
    private int ambientUniform;
    private int shininessUniform;
    private int positionAttrib;
    private int normalAttrib;

    private Mesh sphereMesh;
    private Mesh cylinderMesh;

    private final float[] modelViewMatrix = new float[16];
    private final float[] mvpMatrix = new float[16];
    private final float[] tempMatrix = new float[16];
    private final float[] bondMatrix = new float[16];

    private static final float[] BOND_COLOR = new float[]{0.82f, 0.86f, 0.91f, 1.0f};
    private static final float[] ENERGY_GLOW_COLOR = new float[]{0.22f, 0.85f, 0.98f, 0.72f};

    public void createOnGlThread() {
        program = ShaderUtil.createProgram(VERTEX_SHADER, FRAGMENT_SHADER);
        mvpMatrixUniform = GLES20.glGetUniformLocation(program, "u_MvpMatrix");
        modelViewMatrixUniform = GLES20.glGetUniformLocation(program, "u_ModelViewMatrix");
        colorUniform = GLES20.glGetUniformLocation(program, "u_Color");
        ambientUniform = GLES20.glGetUniformLocation(program, "u_Ambient");
        shininessUniform = GLES20.glGetUniformLocation(program, "u_Shininess");
        positionAttrib = GLES20.glGetAttribLocation(program, "a_Position");
        normalAttrib = GLES20.glGetAttribLocation(program, "a_Normal");

        sphereMesh = createSphereMesh(20, 28);
        cylinderMesh = createCylinderMesh(16);
    }

    public void beginBatch() {
        GLES20.glUseProgram(program);
        GLES20.glEnableVertexAttribArray(positionAttrib);
        GLES20.glEnableVertexAttribArray(normalAttrib);
    }

    public void endBatch() {
        GLES20.glDisableVertexAttribArray(positionAttrib);
        GLES20.glDisableVertexAttribArray(normalAttrib);
    }

    public void drawAtom(
            float[] viewMatrix,
            float[] projMatrix,
            float[] parentModelMatrix,
            float x,
            float y,
            float z,
            float radius,
            float[] rgba,
            float lightIntensity) {
        Matrix.setIdentityM(tempMatrix, 0);
        Matrix.translateM(tempMatrix, 0, x, y, z);
        Matrix.scaleM(tempMatrix, 0, radius, radius, radius);
        Matrix.multiplyMM(bondMatrix, 0, parentModelMatrix, 0, tempMatrix, 0);

        drawMesh(sphereMesh, viewMatrix, projMatrix, bondMatrix, rgba, Math.max(0.32f, 0.36f * lightIntensity), 42.0f);
    }

    public void drawEnergyGlow(
            float[] viewMatrix,
            float[] projMatrix,
            float[] parentModelMatrix,
            float radius) {
        GLES20.glEnable(GLES20.GL_BLEND);
        GLES20.glBlendFunc(GLES20.GL_SRC_ALPHA, GLES20.GL_ONE_MINUS_SRC_ALPHA);
        Matrix.setIdentityM(tempMatrix, 0);
        Matrix.scaleM(tempMatrix, 0, radius, radius, radius);
        Matrix.multiplyMM(bondMatrix, 0, parentModelMatrix, 0, tempMatrix, 0);
        drawMesh(sphereMesh, viewMatrix, projMatrix, bondMatrix, ENERGY_GLOW_COLOR, 0.85f, 16.0f);
        GLES20.glDisable(GLES20.GL_BLEND);
    }

    public void drawBond(
            float[] viewMatrix,
            float[] projMatrix,
            float[] parentModelMatrix,
            float x1,
            float y1,
            float z1,
            float x2,
            float y2,
            float z2,
            int bondOrder,
            float lightIntensity) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float dz = z2 - z1;
        float len = (float) Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-5f) {
            return;
        }

        float nx = dx / len;
        float ny = dy / len;
        float nz = dz / len;

        // Perpendicular vector for multi-bond separation (prefer XY plane when bonds lie in XY)
        float refX = 0f;
        float refY = 0f;
        float refZ = 1f;
        if (Math.abs(nz) > 0.9f) {
            refX = 0f;
            refY = 1f;
            refZ = 0f;
        }
        float px = ny * refZ - nz * refY;
        float py = nz * refX - nx * refZ;
        float pz = nx * refY - ny * refX;
        float pLen = (float) Math.sqrt(px * px + py * py + pz * pz);
        if (pLen > 1e-5f) {
            px /= pLen;
            py /= pLen;
            pz /= pLen;
        }

        int count = Math.max(1, Math.min(3, bondOrder));
        float rodRadius = count == 1 ? 0.0085f : (count == 2 ? 0.0058f : 0.0046f);
        float spacing = count == 2 ? 0.0115f : (count == 3 ? 0.0135f : 0f);

        for (int i = 0; i < count; i++) {
            float offsetFactor = (i - (count - 1) * 0.5f) * spacing;
            float ox = px * offsetFactor;
            float oy = py * offsetFactor;
            float oz = pz * offsetFactor;
            drawSingleCylinder(
                    viewMatrix,
                    projMatrix,
                    parentModelMatrix,
                    x1 + ox, y1 + oy, z1 + oz,
                    nx, ny, nz,
                    len,
                    rodRadius,
                    lightIntensity);
        }
    }

    private void drawSingleCylinder(
            float[] viewMatrix,
            float[] projMatrix,
            float[] parentModelMatrix,
            float startX,
            float startY,
            float startZ,
            float dirX,
            float dirY,
            float dirZ,
            float length,
            float radius,
            float lightIntensity) {
        // Rotate unit Y-axis (0,1,0) to (dirX, dirY, dirZ)
        float dot = Math.max(-1f, Math.min(1f, dirY));
        Matrix.setIdentityM(tempMatrix, 0);
        Matrix.translateM(tempMatrix, 0, startX, startY, startZ);

        if (dot < -0.9999f) {
            Matrix.rotateM(tempMatrix, 0, 180f, 1f, 0f, 0f);
        } else if (dot < 0.9999f) {
            // cross((0,1,0), dir) = (dirZ, 0, -dirX)
            float ax = dirZ;
            float az = -dirX;
            float angleDeg = (float) Math.toDegrees(Math.acos(dot));
            Matrix.rotateM(tempMatrix, 0, angleDeg, ax, 0f, az);
        }

        Matrix.scaleM(tempMatrix, 0, radius, length, radius);
        Matrix.multiplyMM(bondMatrix, 0, parentModelMatrix, 0, tempMatrix, 0);

        drawMesh(cylinderMesh, viewMatrix, projMatrix, bondMatrix, BOND_COLOR, Math.max(0.32f, 0.36f * lightIntensity), 28.0f);
    }

    private void drawMesh(
            Mesh mesh,
            float[] viewMatrix,
            float[] projMatrix,
            float[] modelMatrix,
            float[] rgba,
            float ambient,
            float shininess) {
        Matrix.multiplyMM(modelViewMatrix, 0, viewMatrix, 0, modelMatrix, 0);
        Matrix.multiplyMM(mvpMatrix, 0, projMatrix, 0, modelViewMatrix, 0);

        GLES20.glUniformMatrix4fv(modelViewMatrixUniform, 1, false, modelViewMatrix, 0);
        GLES20.glUniformMatrix4fv(mvpMatrixUniform, 1, false, mvpMatrix, 0);
        GLES20.glUniform4fv(colorUniform, 1, rgba, 0);
        GLES20.glUniform1f(ambientUniform, ambient);
        GLES20.glUniform1f(shininessUniform, shininess);

        mesh.vertices.position(0);
        GLES20.glVertexAttribPointer(positionAttrib, 3, GLES20.GL_FLOAT, false, 0, mesh.vertices);
        mesh.normals.position(0);
        GLES20.glVertexAttribPointer(normalAttrib, 3, GLES20.GL_FLOAT, false, 0, mesh.normals);

        mesh.indices.position(0);
        GLES20.glDrawElements(GLES20.GL_TRIANGLES, mesh.indexCount, GLES20.GL_UNSIGNED_SHORT, mesh.indices);
    }

    private static final class Mesh {
        final FloatBuffer vertices;
        final FloatBuffer normals;
        final ShortBuffer indices;
        final int indexCount;

        Mesh(float[] v, float[] n, short[] idx) {
            vertices = ByteBuffer.allocateDirect(v.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            vertices.put(v).position(0);

            normals = ByteBuffer.allocateDirect(n.length * 4).order(ByteOrder.nativeOrder()).asFloatBuffer();
            normals.put(n).position(0);

            indices = ByteBuffer.allocateDirect(idx.length * 2).order(ByteOrder.nativeOrder()).asShortBuffer();
            indices.put(idx).position(0);
            indexCount = idx.length;
        }
    }

    private static Mesh createSphereMesh(int stacks, int slices) {
        int vertCount = (stacks + 1) * (slices + 1);
        float[] v = new float[vertCount * 3];
        float[] n = new float[vertCount * 3];
        short[] idx = new short[stacks * slices * 6];

        int vi = 0;
        for (int i = 0; i <= stacks; i++) {
            double phi = Math.PI * i / stacks;
            float sinPhi = (float) Math.sin(phi);
            float cosPhi = (float) Math.cos(phi);
            for (int j = 0; j <= slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                float x = (float) (sinPhi * Math.cos(theta));
                float y = cosPhi;
                float z = (float) (sinPhi * Math.sin(theta));
                v[vi] = x;
                v[vi + 1] = y;
                v[vi + 2] = z;
                n[vi] = x;
                n[vi + 1] = y;
                n[vi + 2] = z;
                vi += 3;
            }
        }

        int ii = 0;
        for (int i = 0; i < stacks; i++) {
            for (int j = 0; j < slices; j++) {
                short first = (short) (i * (slices + 1) + j);
                short second = (short) (first + slices + 1);
                idx[ii++] = first;
                idx[ii++] = second;
                idx[ii++] = (short) (first + 1);

                idx[ii++] = second;
                idx[ii++] = (short) (second + 1);
                idx[ii++] = (short) (first + 1);
            }
        }
        return new Mesh(v, n, idx);
    }

    private static Mesh createCylinderMesh(int slices) {
        int vertCount = (slices + 1) * 2;
        float[] v = new float[vertCount * 3];
        float[] n = new float[vertCount * 3];
        short[] idx = new short[slices * 6];

        int vi = 0;
        for (int ring = 0; ring <= 1; ring++) {
            float y = ring;
            for (int j = 0; j <= slices; j++) {
                double theta = 2.0 * Math.PI * j / slices;
                float x = (float) Math.cos(theta);
                float z = (float) Math.sin(theta);
                v[vi] = x;
                v[vi + 1] = y;
                v[vi + 2] = z;
                n[vi] = x;
                n[vi + 1] = 0f;
                n[vi + 2] = z;
                vi += 3;
            }
        }

        int ii = 0;
        for (int j = 0; j < slices; j++) {
            short b0 = (short) j;
            short b1 = (short) (j + 1);
            short t0 = (short) (slices + 1 + j);
            short t1 = (short) (slices + 1 + j + 1);

            idx[ii++] = b0;
            idx[ii++] = t0;
            idx[ii++] = b1;

            idx[ii++] = b1;
            idx[ii++] = t0;
            idx[ii++] = t1;
        }
        return new Mesh(v, n, idx);
    }
}
