package com.example.model;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Offline catalog of the 10 core 3D molecules with accurate VSEPR geometry and bond orders.
 */
public final class MoleculeCatalog {

    private static final float BOND_LEN = 0.125f;
    private static final List<Molecule> MOLECULES;
    private static final Map<String, Molecule> BY_ID;

    static {
        List<Molecule> list = new ArrayList<>();

        // 1. Water (H2O) - Bent, 104.5°
        float waterHalfRad = (float) Math.toRadians(104.5 / 2.0);
        float waterDx = (float) (BOND_LEN * Math.sin(waterHalfRad));
        float waterDy = (float) (BOND_LEN * Math.cos(waterHalfRad));
        list.add(new Molecule(
                "h2o",
                "Water",
                "H\u2082O",
                "Bent",
                "104.5\u00B0",
                "18.02 g/mol",
                "Polar",
                "Two hydrogen atoms bonded to oxygen at 104.5\u00B0 due to two lone electron pairs.",
                Arrays.asList(
                        new AtomNode(Element.OXYGEN, 0f, 0.025f, 0f),
                        new AtomNode(Element.HYDROGEN, -waterDx, 0.025f - waterDy, 0f),
                        new AtomNode(Element.HYDROGEN, waterDx, 0.025f - waterDy, 0f)
                ),
                Arrays.asList(
                        new BondEdge(0, 1, 1),
                        new BondEdge(0, 2, 1)
                )
        ));

        // 2. Carbon Dioxide (CO2) - Linear, 180°, 2 double bonds
        float co2Len = BOND_LEN * 1.12f;
        list.add(new Molecule(
                "co2",
                "Carbon Dioxide",
                "CO\u2082",
                "Linear",
                "180\u00B0",
                "44.01 g/mol",
                "Nonpolar",
                "Linear arrangement with two symmetric C=O double bonds canceling dipole moments.",
                Arrays.asList(
                        new AtomNode(Element.CARBON, 0f, 0f, 0f),
                        new AtomNode(Element.OXYGEN, -co2Len, 0f, 0f),
                        new AtomNode(Element.OXYGEN, co2Len, 0f, 0f)
                ),
                Arrays.asList(
                        new BondEdge(0, 1, 2),
                        new BondEdge(0, 2, 2)
                )
        ));

        // 3. Methane (CH4) - Tetrahedral, 109.5°, 4 single bonds
        float tet = (float) (BOND_LEN / Math.sqrt(3.0));
        list.add(new Molecule(
                "ch4",
                "Methane",
                "CH\u2084",
                "Tetrahedral",
                "109.5\u00B0",
                "16.04 g/mol",
                "Nonpolar",
                "Four equivalent C\u2013H single bonds arranged symmetrically at 109.5\u00B0 tetrahedral angles.",
                Arrays.asList(
                        new AtomNode(Element.CARBON, 0f, 0f, 0f),
                        new AtomNode(Element.HYDROGEN, tet, tet, tet),
                        new AtomNode(Element.HYDROGEN, tet, -tet, -tet),
                        new AtomNode(Element.HYDROGEN, -tet, tet, -tet),
                        new AtomNode(Element.HYDROGEN, -tet, -tet, tet)
                ),
                Arrays.asList(
                        new BondEdge(0, 1, 1),
                        new BondEdge(0, 2, 1),
                        new BondEdge(0, 3, 1),
                        new BondEdge(0, 4, 1)
                )
        ));

        // 4. Ammonia (NH3) - Trigonal Pyramidal, 107.0°, 3 single bonds
        // cos(107°) = 1.5*cos²(alpha) - 0.5 => cos(alpha) = 0.3720, sin(alpha) = 0.9282
        float nhCos = 0.3720f;
        float nhSin = 0.9282f;
        float nhYTop = 0.024f;
        float nhYBase = nhYTop - BOND_LEN * nhCos;
        float nhRad = BOND_LEN * nhSin;
        list.add(new Molecule(
                "nh3",
                "Ammonia",
                "NH\u2083",
                "Trigonal Pyramidal",
                "107.0\u00B0",
                "17.03 g/mol",
                "Polar",
                "Three N\u2013H bonds pushed slightly downward by one lone electron pair on nitrogen.",
                Arrays.asList(
                        new AtomNode(Element.NITROGEN, 0f, nhYTop, 0f),
                        new AtomNode(Element.HYDROGEN, nhRad, nhYBase, 0f),
                        new AtomNode(Element.HYDROGEN, (float) (nhRad * Math.cos(2.0 * Math.PI / 3.0)), nhYBase, (float) (nhRad * Math.sin(2.0 * Math.PI / 3.0))),
                        new AtomNode(Element.HYDROGEN, (float) (nhRad * Math.cos(4.0 * Math.PI / 3.0)), nhYBase, (float) (nhRad * Math.sin(4.0 * Math.PI / 3.0)))
                ),
                Arrays.asList(
                        new BondEdge(0, 1, 1),
                        new BondEdge(0, 2, 1),
                        new BondEdge(0, 3, 1)
                )
        ));

        // 5. Oxygen (O2) - Linear diatomic, double bond
        float o2Half = 0.062f;
        list.add(new Molecule(
                "o2",
                "Oxygen",
                "O\u2082",
                "Linear (Diatomic)",
                "180\u00B0",
                "32.00 g/mol",
                "Nonpolar",
                "Diatomic oxygen molecule joined by a strong O=O double covalent bond.",
                Arrays.asList(
                        new AtomNode(Element.OXYGEN, -o2Half, 0f, 0f),
                        new AtomNode(Element.OXYGEN, o2Half, 0f, 0f)
                ),
                Collections.singletonList(
                        new BondEdge(0, 1, 2)
                )
        ));

        // 6. Nitrogen (N2) - Linear diatomic, triple bond
        float n2Half = 0.058f;
        list.add(new Molecule(
                "n2",
                "Nitrogen",
                "N\u2082",
                "Linear (Diatomic)",
                "180\u00B0",
                "28.01 g/mol",
                "Nonpolar",
                "Diatomic nitrogen bound by an exceptionally strong N\u2261N triple bond.",
                Arrays.asList(
                        new AtomNode(Element.NITROGEN, -n2Half, 0f, 0f),
                        new AtomNode(Element.NITROGEN, n2Half, 0f, 0f)
                ),
                Collections.singletonList(
                        new BondEdge(0, 1, 3)
                )
        ));

        // 7. Hydrogen (H2) - Linear diatomic, single bond
        float h2Half = 0.048f;
        list.add(new Molecule(
                "h2",
                "Hydrogen",
                "H\u2082",
                "Linear (Diatomic)",
                "180\u00B0",
                "2.02 g/mol",
                "Nonpolar",
                "The simplest diatomic molecule formed by two hydrogen atoms sharing one electron pair.",
                Arrays.asList(
                        new AtomNode(Element.HYDROGEN, -h2Half, 0f, 0f),
                        new AtomNode(Element.HYDROGEN, h2Half, 0f, 0f)
                ),
                Collections.singletonList(
                        new BondEdge(0, 1, 1)
                )
        ));

        // 8. Ozone (O3) - Bent, 116.8°, resonance (1 double + 1 single bond)
        float ozoneHalfRad = (float) Math.toRadians(116.8 / 2.0);
        float ozoneLen = BOND_LEN * 1.06f;
        float ozoneDx = (float) (ozoneLen * Math.sin(ozoneHalfRad));
        float ozoneDy = (float) (ozoneLen * Math.cos(ozoneHalfRad));
        list.add(new Molecule(
                "o3",
                "Ozone",
                "O\u2083",
                "Bent",
                "116.8\u00B0",
                "48.00 g/mol",
                "Polar",
                "Triatomic oxygen allotrope with a 116.8\u00B0 bent geometry and delocalized bonding.",
                Arrays.asList(
                        new AtomNode(Element.OXYGEN, 0f, 0.025f, 0f),
                        new AtomNode(Element.OXYGEN, -ozoneDx, 0.025f - ozoneDy, 0f),
                        new AtomNode(Element.OXYGEN, ozoneDx, 0.025f - ozoneDy, 0f)
                ),
                Arrays.asList(
                        new BondEdge(0, 1, 2),
                        new BondEdge(0, 2, 1)
                )
        ));

        // 9. Sulfur Dioxide (SO2) - Bent, 119.0°, 2 double bonds
        float so2HalfRad = (float) Math.toRadians(119.0 / 2.0);
        float so2Len = BOND_LEN * 1.15f;
        float so2Dx = (float) (so2Len * Math.sin(so2HalfRad));
        float so2Dy = (float) (so2Len * Math.cos(so2HalfRad));
        list.add(new Molecule(
                "so2",
                "Sulfur Dioxide",
                "SO\u2082",
                "Bent",
                "119.0\u00B0",
                "64.07 g/mol",
                "Polar",
                "Central sulfur double-bonded to two oxygens with a 119\u00B0 bent shape.",
                Arrays.asList(
                        new AtomNode(Element.SULFUR, 0f, 0.025f, 0f),
                        new AtomNode(Element.OXYGEN, -so2Dx, 0.025f - so2Dy, 0f),
                        new AtomNode(Element.OXYGEN, so2Dx, 0.025f - so2Dy, 0f)
                ),
                Arrays.asList(
                        new BondEdge(0, 1, 2),
                        new BondEdge(0, 2, 2)
                )
        ));

        // 10. Hydrogen Chloride (HCl) - Linear diatomic, single bond
        list.add(new Molecule(
                "hcl",
                "Hydrogen Chloride",
                "HCl",
                "Linear (Diatomic)",
                "180\u00B0",
                "36.46 g/mol",
                "Polar",
                "Polar covalent bond between small hydrogen and larger electronegative chlorine.",
                Arrays.asList(
                        new AtomNode(Element.HYDROGEN, -0.064f, 0f, 0f),
                        new AtomNode(Element.CHLORINE, 0.054f, 0f, 0f)
                ),
                Collections.singletonList(
                        new BondEdge(0, 1, 1)
                )
        ));

        MOLECULES = Collections.unmodifiableList(list);
        Map<String, Molecule> map = new LinkedHashMap<>();
        for (Molecule m : list) {
            map.put(m.id, m);
        }
        BY_ID = Collections.unmodifiableMap(map);
    }

    private MoleculeCatalog() {
    }

    public static List<Molecule> getAll() {
        return MOLECULES;
    }

    public static Molecule getById(String id) {
        Molecule m = BY_ID.get(id);
        return m != null ? m : MOLECULES.get(0);
    }
}
