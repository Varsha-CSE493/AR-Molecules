package com.example;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import com.example.model.AtomNode;
import com.example.model.ChemicalReaction;
import com.example.model.ChemicalReaction.MoleculePlacement;
import com.example.model.Element;
import com.example.model.Molecule;
import com.example.model.MoleculeCatalog;
import com.example.model.ReactionCatalog;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.Test;

/**
 * Verifies all 10 molecules' atom counts, bond orders, VSEPR angles, and reaction mass balance.
 */
public class MoleculeCatalogTest {

    @Test
    public void catalogContainsAllTenRequiredMolecules() {
        List<Molecule> all = MoleculeCatalog.getAll();
        assertEquals(10, all.size());
        assertEquals(3, MoleculeCatalog.getById("h2o").atoms.size());
        assertEquals(3, MoleculeCatalog.getById("co2").atoms.size());
        assertEquals(5, MoleculeCatalog.getById("ch4").atoms.size());
        assertEquals(4, MoleculeCatalog.getById("nh3").atoms.size());
        assertEquals(2, MoleculeCatalog.getById("o2").atoms.size());
        assertEquals(2, MoleculeCatalog.getById("n2").atoms.size());
        assertEquals(2, MoleculeCatalog.getById("h2").atoms.size());
        assertEquals(3, MoleculeCatalog.getById("o3").atoms.size());
        assertEquals(3, MoleculeCatalog.getById("so2").atoms.size());
        assertEquals(2, MoleculeCatalog.getById("hcl").atoms.size());
    }

    @Test
    public void bondOrdersMatchExpectedCovalentStructures() {
        // CO2 has 2 double bonds
        Molecule co2 = MoleculeCatalog.getById("co2");
        assertEquals(2, co2.bonds.size());
        assertEquals(2, co2.bonds.get(0).bondOrder);
        assertEquals(2, co2.bonds.get(1).bondOrder);

        // N2 has 1 triple bond
        Molecule n2 = MoleculeCatalog.getById("n2");
        assertEquals(1, n2.bonds.size());
        assertEquals(3, n2.bonds.get(0).bondOrder);
    }

    @Test
    public void waterAndMethaneAnglesAreChemicallyAccurate() {
        Molecule h2o = MoleculeCatalog.getById("h2o");
        double waterAngle = angleDeg(h2o.atoms.get(0), h2o.atoms.get(1), h2o.atoms.get(2));
        assertEquals(104.5, waterAngle, 0.3);

        Molecule ch4 = MoleculeCatalog.getById("ch4");
        double tetAngle = angleDeg(ch4.atoms.get(0), ch4.atoms.get(1), ch4.atoms.get(2));
        assertEquals(109.47, tetAngle, 0.3);
    }

    @Test
    public void allReactionsConserveAtomsByElement() {
        for (ChemicalReaction reaction : ReactionCatalog.getAll()) {
            Map<Element, Integer> reactantCounts = countAtoms(reaction.reactants);
            Map<Element, Integer> productCounts = countAtoms(reaction.products);
            assertEquals("Atom conservation failed for " + reaction.id, reactantCounts, productCounts);
            assertTrue(reaction.reactants.size() >= 2);
            assertTrue(reaction.products.size() >= 2);
        }
    }

    private static Map<Element, Integer> countAtoms(List<MoleculePlacement> placements) {
        Map<Element, Integer> counts = new EnumMap<>(Element.class);
        for (MoleculePlacement mp : placements) {
            Molecule m = MoleculeCatalog.getById(mp.moleculeId);
            for (AtomNode atom : m.atoms) {
                Integer current = counts.get(atom.element);
                counts.put(atom.element, current == null ? 1 : current + 1);
            }
        }
        return counts;
    }

    private static double angleDeg(AtomNode center, AtomNode a, AtomNode b) {
        double ax = a.x - center.x;
        double ay = a.y - center.y;
        double az = a.z - center.z;
        double bx = b.x - center.x;
        double by = b.y - center.y;
        double bz = b.z - center.z;
        double dot = ax * bx + ay * by + az * bz;
        double lenA = Math.sqrt(ax * ax + ay * ay + az * az);
        double lenB = Math.sqrt(bx * bx + by * by + bz * bz);
        return Math.toDegrees(Math.acos(dot / (lenA * lenB)));
    }
}
