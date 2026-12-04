import { getMoleculeById } from './molecules.js';

export const REACTIONS = [
  {
    id: 'water_formation',
    title: 'Formation of Water',
    equation: '2H₂ + O₂ → 2H₂O',
    energyLabel: 'Exothermic',
    explanation:
      'Two diatomic hydrogen molecules react with one oxygen molecule. Original H–H and O=O bonds break, and four new polar covalent O–H bonds form to yield two bent water molecules.',
    reactants: [
      { id: 'h2', count: 2 },
      { id: 'o2', count: 1 }
    ],
    products: [{ id: 'h2o', count: 2 }],
    isPhotosynthesis: false
  },
  {
    id: 'co2_formation',
    title: 'Formation of Carbon Dioxide',
    equation: 'C + O₂ → CO₂',
    energyLabel: 'Exothermic',
    explanation:
      'A carbon atom combines with one diatomic oxygen molecule. The O=O bond reorganizes so carbon shares two double bonds (O=C=O) in a linear geometry.',
    reactants: [
      { id: 'c', count: 1 },
      { id: 'o2', count: 1 }
    ],
    products: [{ id: 'co2', count: 1 }],
    isPhotosynthesis: false
  },
  {
    id: 'methane_combustion',
    title: 'Methane Combustion',
    equation: 'CH₄ + 2O₂ → CO₂ + 2H₂O',
    energyLabel: 'Exothermic Combustion',
    explanation:
      'Methane burns completely in oxygen: four C–H bonds and two O=O bonds break, releasing heat as one linear CO₂ molecule and two H₂O molecules form.',
    reactants: [
      { id: 'ch4', count: 1 },
      { id: 'o2', count: 2 }
    ],
    products: [
      { id: 'co2', count: 1 },
      { id: 'h2o', count: 2 }
    ],
    isPhotosynthesis: false
  },
  {
    id: 'hydrogen_combustion',
    title: 'Hydrogen Combustion',
    equation: '2H₂ + O₂ → 2H₂O',
    energyLabel: 'Rapid Exothermic',
    explanation:
      'Clean hydrogen fuel combustion releases energy as hydrogen and oxygen molecules collide, break bonds, and form pure water vapor.',
    reactants: [
      { id: 'h2', count: 2 },
      { id: 'o2', count: 1 }
    ],
    products: [{ id: 'h2o', count: 2 }],
    isPhotosynthesis: false
  },
  {
    id: 'photosynthesis',
    title: 'Photosynthesis',
    equation: '6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂',
    energyLabel: 'Endothermic (Sunlight)',
    explanation:
      'Plants absorb sunlight energy to convert six carbon dioxide and six water molecules into one glucose sugar ring (C₆H₁₂O₆) and six oxygen molecules.',
    reactants: [
      { id: 'co2', count: 6 },
      { id: 'h2o', count: 6 }
    ],
    products: [
      { id: 'c6h12o6', count: 1 },
      { id: 'o2', count: 6 }
    ],
    isPhotosynthesis: true
  }
];

export function getReactionById(id) {
  return REACTIONS.find((r) => r.id === id) || REACTIONS[0];
}

export function countElementsInList(items) {
  const counts = {};
  for (const item of items) {
    const mol = getMoleculeById(item.id);
    for (const atom of mol.atoms) {
      counts[atom.el] = (counts[atom.el] || 0) + item.count;
    }
  }
  return counts;
}

export function verifyReactionBalance(reaction) {
  const rCounts = countElementsInList(reaction.reactants);
  const pCounts = countElementsInList(reaction.products);
  const keys = new Set([...Object.keys(rCounts), ...Object.keys(pCounts)]);
  for (const k of keys) {
    if ((rCounts[k] || 0) !== (pCounts[k] || 0)) {
      return false;
    }
  }
  return true;
}

export function findMatchingReactionByQuantities(reactantMap) {
  // reactantMap: { moleculeId: count } with count > 0
  const entries = Object.entries(reactantMap).filter(([, qty]) => qty > 0);
  if (!entries.length) return null;

  for (const rxn of REACTIONS) {
    if (rxn.reactants.length !== entries.length) continue;
    const allMatch = rxn.reactants.every((req) => reactantMap[req.id] === req.count);
    if (allMatch) {
      return rxn;
    }
  }
  return null;
}
