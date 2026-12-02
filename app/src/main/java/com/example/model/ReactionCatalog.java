package com.example.model;

import com.example.model.ChemicalReaction.MoleculePlacement;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Predefined balanced chemical reactions composed from molecules in MoleculeCatalog.
 */
public final class ReactionCatalog {

    private static final List<ChemicalReaction> REACTIONS = Collections.unmodifiableList(Arrays.asList(
            new ChemicalReaction(
                    "water_formation",
                    "Water Synthesis",
                    "2 H\u2082 + O\u2082 \u2192 2 H\u2082O",
                    "Exothermic",
                    "Two hydrogen molecules react with one oxygen molecule to form two bent water molecules.",
                    Arrays.asList(
                            new MoleculePlacement("h2", -0.20f, 0.04f, -0.06f),
                            new MoleculePlacement("h2", -0.20f, -0.03f, 0.09f),
                            new MoleculePlacement("o2", 0.20f, 0.01f, 0f)
                    ),
                    Arrays.asList(
                            new MoleculePlacement("h2o", -0.15f, 0.02f, 0f),
                            new MoleculePlacement("h2o", 0.15f, 0.02f, 0f)
                    )
            ),
            new ChemicalReaction(
                    "methane_combustion",
                    "Methane Combustion",
                    "CH\u2084 + 2 O\u2082 \u2192 CO\u2082 + 2 H\u2082O",
                    "Exothermic",
                    "Methane burns in oxygen, rearranging bonds into linear carbon dioxide and two water molecules.",
                    Arrays.asList(
                            new MoleculePlacement("ch4", -0.22f, 0.02f, 0f),
                            new MoleculePlacement("o2", 0.18f, 0.05f, -0.08f),
                            new MoleculePlacement("o2", 0.18f, -0.03f, 0.09f)
                    ),
                    Arrays.asList(
                            new MoleculePlacement("co2", -0.18f, 0.04f, 0f),
                            new MoleculePlacement("h2o", 0.16f, 0.04f, -0.08f),
                            new MoleculePlacement("h2o", 0.16f, -0.03f, 0.09f)
                    )
            ),
            new ChemicalReaction(
                    "haber_ammonia",
                    "Ammonia Synthesis",
                    "N\u2082 + 3 H\u2082 \u2192 2 NH\u2083",
                    "Haber-Bosch",
                    "Nitrogen's triple bond and three hydrogen single bonds reorganize into two ammonia pyramids.",
                    Arrays.asList(
                            new MoleculePlacement("n2", -0.20f, 0.02f, 0f),
                            new MoleculePlacement("h2", 0.18f, 0.08f, -0.06f),
                            new MoleculePlacement("h2", 0.22f, 0.00f, 0.08f),
                            new MoleculePlacement("h2", 0.14f, -0.07f, -0.02f)
                    ),
                    Arrays.asList(
                            new MoleculePlacement("nh3", -0.16f, 0.01f, 0f),
                            new MoleculePlacement("nh3", 0.16f, 0.01f, 0f)
                    )
            ),
            new ChemicalReaction(
                    "ozone_formation",
                    "Ozone Formation",
                    "3 O\u2082 \u2192 2 O\u2083",
                    "Endothermic",
                    "Three diatomic oxygen molecules absorb UV energy to form two bent ozone molecules.",
                    Arrays.asList(
                            new MoleculePlacement("o2", -0.20f, 0.04f, -0.06f),
                            new MoleculePlacement("o2", 0.20f, 0.04f, -0.06f),
                            new MoleculePlacement("o2", 0.0f, -0.04f, 0.12f)
                    ),
                    Arrays.asList(
                            new MoleculePlacement("o3", -0.16f, 0.02f, 0f),
                            new MoleculePlacement("o3", 0.16f, 0.02f, 0f)
                    )
            )
    ));

    private ReactionCatalog() {
    }

    public static List<ChemicalReaction> getAll() {
        return REACTIONS;
    }

    public static ChemicalReaction getById(String id) {
        for (ChemicalReaction r : REACTIONS) {
            if (r.id.equals(id)) {
                return r;
            }
        }
        return REACTIONS.get(0);
    }
}
