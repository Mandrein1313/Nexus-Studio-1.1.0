package com.nexusstudio.engine.engine.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Entity node in a Nexus scene. */
public final class GameObject {
    private final String id;
    private String name;
    private boolean active = true;
    private final Transform transform = new Transform();
    private final List<Component> components = new ArrayList<>();

    public GameObject(String id, String name) { this.id=id; this.name=name; }
    public String getId() { return id; }
    public String getName() { return name; }
    public void setName(String value) { name=value; }
    public boolean isActive() { return active; }
    public void setActive(boolean value) { active=value; }
    public Transform getTransform() { return transform; }
    public <T extends Component> T addComponent(T component) {
        if (component == null) throw new IllegalArgumentException("component == null");
        components.add(component); component.attach(this); return component;
    }
    public <T extends Component> T getComponent(Class<T> type) {
        for (Component c : components) if (type.isInstance(c)) return type.cast(c);
        return null;
    }
    public List<Component> getComponents() { return Collections.unmodifiableList(components); }
    void update(float dt) {
        if (!active) return;
        for (Component c : new ArrayList<>(components)) if (c.isEnabled()) c.update(dt);
    }
    void destroy() { for (Component c : components) c.onDestroy(); components.clear(); }
}
