package com.nexusstudio.engine.engine.core;

/** Lightweight engine lifecycle. Rendering backends are attached by the host Activity. */
public final class NexusEngine {
    public static final String VERSION = "0.1.0-alpha";
    private Scene activeScene;
    private boolean running;
    public void setScene(Scene scene) { activeScene=scene; }
    public Scene getScene() { return activeScene; }
    public void start() { running=true; }
    public void pause() { running=false; }
    public boolean isRunning() { return running; }
    public void update(float deltaSeconds) { if (running && activeScene != null) activeScene.update(deltaSeconds); }
    public void dispose() { pause(); if (activeScene != null) activeScene.clear(); activeScene=null; }
}
