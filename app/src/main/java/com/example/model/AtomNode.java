package com.example.model;

/**
 * Immutable atom position inside a molecule's local 3D coordinate space (meters).
 */
public final class AtomNode {
    public final Element element;
    public final float x;
    public final float y;
    public final float z;

    public AtomNode(Element element, float x, float y, float z) {
        this.element = element;
        this.x = x;
        this.y = y;
        this.z = z;
    }
}
