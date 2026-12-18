package com.nexusstudio.engine.engine.core;

/** Base class for behaviours attached to a GameObject. */
public abstract class Component {
    private GameObject owner;
    private boolean enabled = true;
    final void attach(GameObject gameObject) { owner = gameObject; onAttach(); }
    public GameObject getGameObject() { return owner; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean value) { enabled = value; }
    protected void onAttach() {}
    public void start() {}
    public void update(float deltaSeconds) {}
    public void onDestroy() {}
}
