package com.nexusstudio.engine.engine.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

/** Owns game objects and advances their components. */
public final class Scene {
    private String name;
    private final List<GameObject> objects = new ArrayList<>();
    public Scene(String name) { this.name=name; }
    public String getName() { return name; }
    public void setName(String value) { name=value; }
    public GameObject createObject(String name) {
        GameObject object = new GameObject(UUID.randomUUID().toString(), name);
        objects.add(object); return object;
    }
    public void addObject(GameObject object) { if (object != null && !objects.contains(object)) objects.add(object); }
    public boolean removeObject(GameObject object) {
        if (objects.remove(object)) { object.destroy(); return true; } return false;
    }
    public List<GameObject> getObjects() { return Collections.unmodifiableList(objects); }
    public void update(float deltaSeconds) {
        float dt = Math.max(0f, Math.min(deltaSeconds, 0.1f));
        for (GameObject object : new ArrayList<>(objects)) object.update(dt);
    }
    public void clear() { for (GameObject object : objects) object.destroy(); objects.clear(); }
}
