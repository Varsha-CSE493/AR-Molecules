package com.example.model;

import java.util.Collections;
import java.util.List;

/**
 * Defines a predefined balanced chemical reaction animatable in AR/3D space.
 */
public final class ChemicalReaction {

    public static final class MoleculePlacement {
        public final String moleculeId;
        public final float offsetX;
        public final float offsetY;
        public final float offsetZ;

        public MoleculePlacement(String moleculeId, float offsetX, float offsetY, float offsetZ) {
            this.moleculeId = moleculeId;
            this.offsetX = offsetX;
            this.offsetY = offsetY;
            this.offsetZ = offsetZ;
        }
    }

    public final String id;
    public final String title;
    public final String equation;
    public final String energyTag;
    public final String summary;
    public final List<MoleculePlacement> reactants;
    public final List<MoleculePlacement> products;

    public ChemicalReaction(
            String id,
            String title,
            String equation,
            String energyTag,
            String summary,
            List<MoleculePlacement> reactants,
            List<MoleculePlacement> products) {
        this.id = id;
        this.title = title;
        this.equation = equation;
        this.energyTag = energyTag;
        this.summary = summary;
        this.reactants = Collections.unmodifiableList(reactants);
        this.products = Collections.unmodifiableList(products);
    }
}
