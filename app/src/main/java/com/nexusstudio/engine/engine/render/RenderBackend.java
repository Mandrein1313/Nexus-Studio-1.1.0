package com.nexusstudio.engine.engine.render;

/** Contract implemented by Nexus-owned 2D and 3D renderers. */
public interface RenderBackend {
    void onSurfaceCreated();
    void onSurfaceChanged(int width, int height);
    void renderFrame();
    void dispose();
}
