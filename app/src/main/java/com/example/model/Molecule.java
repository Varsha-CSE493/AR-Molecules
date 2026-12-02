package com.example.model;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Immutable 3D chemical molecule definition with geometry metadata, atoms, and covalent bonds.
 */
public final class Molecule {
    public final String id;
    public final String name;
    public final String formula;
    public final String geometryName;
    public final String bondAngle;
    public final String molarMass;
    public final String polarity;
    public final String description;
    public final List<AtomNode> atoms;
    public final List<BondEdge> bonds;

    public Molecule(
            String id,
            String name,
            String formula,
            String geometryName,
            String bondAngle,
            String molarMass,
            String polarity,
            String description,
            List<AtomNode> atoms,
            List<BondEdge> bonds) {
        this.id = id;
        this.name = name;
        this.formula = formula;
        this.geometryName = geometryName;
        this.bondAngle = bondAngle;
        this.molarMass = molarMass;
        this.polarity = polarity;
        this.description = description;
        this.atoms = Collections.unmodifiableList(atoms);
        this.bonds = Collections.unmodifiableList(bonds);
    }

    public Set<Element> getUniqueElements() {
        Set<Element> elements = new LinkedHashSet<>();
        for (AtomNode atom : atoms) {
            elements.add(atom.element);
        }
        return elements;
    }

    public String getBondSummary() {
        int singleCount = 0;
        int doubleCount = 0;
        int tripleCount = 0;
        for (BondEdge bond : bonds) {
            if (bond.bondOrder == 1) {
                singleCount++;
            } else if (bond.bondOrder == 2) {
                doubleCount++;
            } else if (bond.bondOrder == 3) {
                tripleCount++;
            }
        }
        StringBuilder sb = new StringBuilder();
        if (tripleCount > 0) {
            sb.append(tripleCount).append(tripleCount == 1 ? " Triple" : " Triple");
        }
        if (doubleCount > 0) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(doubleCount).append(" Double");
        }
        if (singleCount > 0) {
            if (sb.length() > 0) sb.append(", ");
            sb.append(singleCount).append(" Single");
        }
        sb.append(bonds.size() == 1 ? " Bond" : " Bonds");
        return sb.toString();
    }
}
