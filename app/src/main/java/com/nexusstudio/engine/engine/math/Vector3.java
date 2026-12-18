package com.nexusstudio.engine.engine.math;

/** Mutable 3D vector used by Nexus Engine transforms and camera math. */
public final class Vector3 {
    public float x, y, z;
    public Vector3() { this(0f, 0f, 0f); }
    public Vector3(float x, float y, float z) { set(x, y, z); }
    public Vector3 set(float x, float y, float z) { this.x=x; this.y=y; this.z=z; return this; }
    public Vector3 copy() { return new Vector3(x,y,z); }
    public Vector3 add(Vector3 v) { x+=v.x; y+=v.y; z+=v.z; return this; }
    public Vector3 subtract(Vector3 v) { x-=v.x; y-=v.y; z-=v.z; return this; }
    public Vector3 scale(float s) { x*=s; y*=s; z*=s; return this; }
    public float length() { return (float)Math.sqrt(x*x+y*y+z*z); }
    public Vector3 normalize() { float n=length(); if(n>0f) scale(1f/n); return this; }
}
