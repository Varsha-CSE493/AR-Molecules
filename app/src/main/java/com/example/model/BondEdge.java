package com.example.model;

/**
 * Represents a covalent bond between two atom indices in a molecule.
 * bondOrder: 1 = single, 2 = double, 3 = triple.
 */
public final class BondEdge {
    public final int atomA;
    public final int atomB;
    public final int bondOrder;

    public BondEdge(int atomA, int atomB, int bondOrder) {
        this.atomA = atomA;
        this.atomB = atomB;
        this.bondOrder = bondOrder;
    }
}
