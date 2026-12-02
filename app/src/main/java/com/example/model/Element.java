package com.example.model;

/**
 * Chemical elements supported in the AR Chemistry Molecule Visualizer with CPK-accurate colors.
 */
public enum Element {
    HYDROGEN("H", "Hydrogen", 1.008f, 0.028f, new float[]{0.95f, 0.96f, 0.98f, 1.0f}, 0xFFF5F7FA),
    OXYGEN("O", "Oxygen", 15.999f, 0.044f, new float[]{0.93f, 0.24f, 0.24f, 1.0f}, 0xFFEF4444),
    CARBON("C", "Carbon", 12.011f, 0.048f, new float[]{0.18f, 0.19f, 0.22f, 1.0f}, 0xFF27272A),
    NITROGEN("N", "Nitrogen", 14.007f, 0.045f, new float[]{0.16f, 0.43f, 0.94f, 1.0f}, 0xFF2563EB),
    SULFUR("S", "Sulfur", 32.06f, 0.055f, new float[]{0.93f, 0.74f, 0.09f, 1.0f}, 0xFFEAB308),
    CHLORINE("Cl", "Chlorine", 35.45f, 0.056f, new float[]{0.13f, 0.72f, 0.35f, 1.0f}, 0xFF16A34A);

    public final String symbol;
    public final String name;
    public final float atomicMass;
    public final float renderRadiusMeters;
    public final float[] rgba;
    public final int colorArgb;

    Element(String symbol, String name, float atomicMass, float renderRadiusMeters, float[] rgba, int colorArgb) {
        this.symbol = symbol;
        this.name = name;
        this.atomicMass = atomicMass;
        this.renderRadiusMeters = renderRadiusMeters;
        this.rgba = rgba;
        this.colorArgb = colorArgb;
    }
}
