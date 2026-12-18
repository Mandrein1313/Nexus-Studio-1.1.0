package com.nexusstudio.engine.engine.core;

import com.nexusstudio.engine.engine.math.Vector3;

/** Position, Euler rotation and scale shared by 2D and 3D objects. */
public final class Transform {
    public final Vector3 position = new Vector3();
    public final Vector3 rotation = new Vector3();
    public final Vector3 scale = new Vector3(1f, 1f, 1f);
}
