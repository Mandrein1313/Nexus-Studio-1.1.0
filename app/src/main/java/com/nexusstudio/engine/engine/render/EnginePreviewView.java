package com.nexusstudio.engine.engine.render;

import android.content.Context;
import android.opengl.GLSurfaceView;
import android.opengl.GLES20;
import android.opengl.Matrix;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * First Nexus 3D renderer prototype.
 * Uses OpenGL ES 2.0 directly; no third-party game engine is embedded.
 */
public final class EnginePreviewView extends GLSurfaceView implements GLSurfaceView.Renderer {
    private final FloatBuffer vertices;
    private int program;
    private int positionHandle;
    private int colorHandle;
    private int matrixHandle;
    private final float[] projection = new float[16];
    private final float[] view = new float[16];
    private final float[] model = new float[16];
    private final float[] mvp = new float[16];
    private long startNanos;

    private static final String VERTEX =
            "uniform mat4 uMVP; attribute vec3 aPosition; void main(){ gl_Position=uMVP*vec4(aPosition,1.0); }";
    private static final String FRAGMENT =
            "precision mediump float; uniform vec4 uColor; void main(){ gl_FragColor=uColor; }";

    public EnginePreviewView(Context context) {
        super(context);
        setEGLContextClientVersion(2);
        setRenderer(this);
        setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);
        float[] data = {
                0f, 0.85f, 0f,  -0.75f, -0.65f, 0f,  0.75f, -0.65f, 0f,
                0f, 0.45f, -0.8f,  -0.5f, -0.45f, 0.5f,  0.5f, -0.45f, 0.5f
        };
        ByteBuffer bb = ByteBuffer.allocateDirect(data.length * 4).order(ByteOrder.nativeOrder());
        vertices = bb.asFloatBuffer(); vertices.put(data).position(0);
    }

    @Override public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.035f, 0.045f, 0.085f, 1f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        int vs = compile(GLES20.GL_VERTEX_SHADER, VERTEX);
        int fs = compile(GLES20.GL_FRAGMENT_SHADER, FRAGMENT);
        program = GLES20.glCreateProgram();
        GLES20.glAttachShader(program, vs); GLES20.glAttachShader(program, fs);
        GLES20.glLinkProgram(program);
        positionHandle = GLES20.glGetAttribLocation(program, "aPosition");
        colorHandle = GLES20.glGetUniformLocation(program, "uColor");
        matrixHandle = GLES20.glGetUniformLocation(program, "uMVP");
        startNanos = System.nanoTime();
    }

    private int compile(int type, String source) {
        int shader = GLES20.glCreateShader(type);
        GLES20.glShaderSource(shader, source); GLES20.glCompileShader(shader); return shader;
    }

    @Override public void onSurfaceChanged(GL10 gl, int width, int height) {
        GLES20.glViewport(0, 0, width, height);
        float ratio = height == 0 ? 1f : (float) width / height;
        Matrix.frustumM(projection, 0, -ratio, ratio, -1f, 1f, 2f, 10f);
        Matrix.setLookAtM(view, 0, 0f, 0f, 3.5f, 0f, 0f, 0f, 0f, 1f, 0f);
    }

    @Override public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);
        if (program == 0) return;
        float angle = ((System.nanoTime() - startNanos) / 1_000_000_000f) * 32f;
        Matrix.setIdentityM(model, 0);
        Matrix.rotateM(model, 0, angle, 0f, 1f, 0f);
        Matrix.multiplyMM(mvp, 0, view, 0, model, 0);
        Matrix.multiplyMM(mvp, 0, projection, 0, mvp, 0);
        GLES20.glUseProgram(program);
        GLES20.glUniformMatrix4fv(matrixHandle, 1, false, mvp, 0);
        vertices.position(0);
        GLES20.glEnableVertexAttribArray(positionHandle);
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertices);
        GLES20.glUniform4f(colorHandle, 0.05f, 0.92f, 0.62f, 1f);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 0, 3);
        GLES20.glUniform4f(colorHandle, 0.12f, 0.42f, 0.95f, 1f);
        vertices.position(9);
        GLES20.glVertexAttribPointer(positionHandle, 3, GLES20.GL_FLOAT, false, 0, vertices);
        GLES20.glDrawArrays(GLES20.GL_TRIANGLES, 3, 3);
        GLES20.glDisableVertexAttribArray(positionHandle);
    }

    @Override public void onPause() { super.onPause(); }
    @Override public void onResume() { super.onResume(); }
    public void dispose() { queueEvent(() -> { if (program != 0) { GLES20.glDeleteProgram(program); program=0; } }); }
}
