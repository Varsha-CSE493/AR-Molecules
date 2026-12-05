import * as THREE from 'three';

export const ELEMENTS = {
  H: {
    symbol: 'H',
    name: 'Hydrogen',
    atomicNumber: 1,
    atomicMass: 1.008,
    colorHex: '#f8fafc',
    colorInt: 0xf8fafc,
    radius: 0.24,
    roleSummary: 'Lightest element; forms single covalent bonds by sharing one electron.'
  },
  O: {
    symbol: 'O',
    name: 'Oxygen',
    atomicNumber: 8,
    atomicMass: 15.999,
    colorHex: '#ef4444',
    colorInt: 0xef4444,
    radius: 0.36,
    roleSummary: 'Strongly electronegative element; typically forms two covalent bonds or one double bond.'
  },
  C: {
    symbol: 'C',
    name: 'Carbon',
    atomicNumber: 6,
    atomicMass: 12.011,
    colorHex: '#374151',
    colorInt: 0x374151,
    radius: 0.40,
    roleSummary: 'Tetravalent backbone of organic chemistry; forms four covalent bonds in chains or rings.'
  },
  N: {
    symbol: 'N',
    name: 'Nitrogen',
    atomicNumber: 7,
    atomicMass: 14.007,
    colorHex: '#3b82f6',
    colorInt: 0x3b82f6,
    radius: 0.37,
    roleSummary: 'Forms three covalent bonds (including strong triple bonds in N₂) with one lone pair.'
  },
  S: {
    symbol: 'S',
    name: 'Sulfur',
    atomicNumber: 16,
    atomicMass: 32.06,
    colorHex: '#eab308',
    colorInt: 0xeab308,
    radius: 0.44,
    roleSummary: 'Multivalent chalcogen element commonly forming two to six covalent bonds.'
  },
  Cl: {
    symbol: 'Cl',
    name: 'Chlorine',
    atomicNumber: 17,
    atomicMass: 35.45,
    colorHex: '#22c55e',
    colorInt: 0x22c55e,
    radius: 0.45,
    roleSummary: 'Halogen that gains one electron to form chloride ions (Cl⁻) or single covalent bonds.'
  },
  Na: {
    symbol: 'Na',
    name: 'Sodium',
    atomicNumber: 11,
    atomicMass: 22.99,
    colorHex: '#a855f7',
    colorInt: 0xa855f7,
    radius: 0.46,
    roleSummary: 'Alkali metal that donates one valence electron to form positively charged Na⁺ ions.'
  }
};

function buildGlucoseData() {
  // Chair-like pyranose ring (C1, C2, C3, C4, C5, O5) + C6H2OH + 5 OH groups = C6H12O6 (24 atoms)
  const atoms = [
    // 0..4: Ring carbons, 5: Ring oxygen
    { el: 'C', pos: [1.05, -0.10, 0.58], role: 'C1 anomeric carbon bonded to ring oxygen and hydroxyl group.' },
    { el: 'C', pos: [0.52, 0.24, -0.62], role: 'C2 ring carbon carrying an equatorial hydroxyl group.' },
    { el: 'C', pos: [-0.88, -0.10, -0.58], role: 'C3 ring carbon maintaining the 3D chair conformation.' },
    { el: 'C', pos: [-1.20, 0.24, 0.68], role: 'C4 ring carbon bonded to an equatorial hydroxyl group.' },
    { el: 'C', pos: [-0.15, -0.12, 1.56], role: 'C5 ring carbon linking the ring to the C6 hydroxymethyl branch.' },
    { el: 'O', pos: [0.95, 0.22, 1.48], role: 'Ring oxygen (O5) closing the 6-membered glucopyranose ring.' },
    // 6: C6 branch carbon
    { el: 'C', pos: [-0.42, 0.16, 2.95], role: 'C6 exocyclic carbon of the hydroxymethyl (-CH₂OH) group.' },
    // 7..11: Hydroxyl oxygens (O1, O2, O3, O4, O6)
    { el: 'O', pos: [2.15, -0.78, 0.48], role: 'C1 hydroxyl oxygen (anomeric -OH).' },
    { el: 'O', pos: [1.18, -0.12, -1.76], role: 'C2 hydroxyl oxygen participating in hydrogen bonding.' },
    { el: 'O', pos: [-1.62, 0.22, -1.68], role: 'C3 hydroxyl oxygen.' },
    { el: 'O', pos: [-2.42, -0.14, 0.96], role: 'C4 hydroxyl oxygen.' },
    { el: 'O', pos: [-1.46, -0.58, 3.44], role: 'C6 primary alcohol oxygen.' },
    // 12..18: C-H hydrogens (1 each on C1..C5, 2 on C6)
    { el: 'H', pos: [1.15, 0.85, 0.25], role: 'Axial hydrogen attached to C1.' },
    { el: 'H', pos: [0.50, 1.24, -0.58], role: 'Hydrogen attached to C2.' },
    { el: 'H', pos: [-0.90, -1.10, -0.45], role: 'Hydrogen attached to C3.' },
    { el: 'H', pos: [-1.25, 1.24, 0.62], role: 'Hydrogen attached to C4.' },
    { el: 'H', pos: [-0.10, -1.12, 1.44], role: 'Hydrogen attached to C5.' },
    { el: 'H', pos: [0.46, 0.02, 3.50], role: 'First methylene hydrogen on C6.' },
    { el: 'H', pos: [-0.70, 1.15, 3.04], role: 'Second methylene hydrogen on C6.' },
    // 19..23: O-H hydrogens (on O1, O2, O3, O4, O6)
    { el: 'H', pos: [2.78, -0.30, 0.95], role: 'Hydroxyl hydrogen on O1.' },
    { el: 'H', pos: [1.02, 0.42, -2.48], role: 'Hydroxyl hydrogen on O2.' },
    { el: 'H', pos: [-2.45, -0.18, -1.58], role: 'Hydroxyl hydrogen on O3.' },
    { el: 'H', pos: [-2.96, 0.56, 0.68], role: 'Hydroxyl hydrogen on O4.' },
    { el: 'H', pos: [-1.64, -0.35, 4.30], role: 'Hydroxyl hydrogen on O6.' }
  ];

  // Recenter around origin
  let cx = 0, cy = 0, cz = 0;
  for (const a of atoms) {
    cx += a.pos[0];
    cy += a.pos[1];
    cz += a.pos[2];
  }
  cx /= atoms.length;
  cy /= atoms.length;
  cz /= atoms.length;
  for (const a of atoms) {
    a.pos = [
      Number((a.pos[0] - cx).toFixed(3)),
      Number((a.pos[1] - cy).toFixed(3)),
      Number((a.pos[2] - cz).toFixed(3))
    ];
  }

  const bonds = [
    // Ring
    { a: 0, b: 1, order: 1 },
    { a: 1, b: 2, order: 1 },
    { a: 2, b: 3, order: 1 },
    { a: 3, b: 4, order: 1 },
    { a: 4, b: 5, order: 1 },
    { a: 5, b: 0, order: 1 },
    // C5-C6
    { a: 4, b: 6, order: 1 },
    // C-O hydroxyls
    { a: 0, b: 7, order: 1 },
    { a: 1, b: 8, order: 1 },
    { a: 2, b: 9, order: 1 },
    { a: 3, b: 10, order: 1 },
    { a: 6, b: 11, order: 1 },
    // C-H
    { a: 0, b: 12, order: 1 },
    { a: 1, b: 13, order: 1 },
    { a: 2, b: 14, order: 1 },
    { a: 3, b: 15, order: 1 },
    { a: 4, b: 16, order: 1 },
    { a: 6, b: 17, order: 1 },
    { a: 6, b: 18, order: 1 },
    // O-H
    { a: 7, b: 19, order: 1 },
    { a: 8, b: 20, order: 1 },
    { a: 9, b: 21, order: 1 },
    { a: 10, b: 22, order: 1 },
    { a: 11, b: 23, order: 1 }
  ];

  return { atoms, bonds };
}

const glucose = buildGlucoseData();

export const MOLECULES = [
  {
    id: 'h2o',
    name: 'Water',
    formula: 'H₂O',
    weight: '18.015 g/mol',
    geometry: 'Bent (104.5°)',
    bondType: 'Polar Covalent',
    description: 'Essential polar solvent; two lone electron pairs on oxygen bend the H–O–H angle to 104.5°.',
    atoms: [
      { el: 'O', pos: [0, 0.28, 0], role: 'Central oxygen attracts shared electrons, creating a partial negative charge.' },
      { el: 'H', pos: [-0.79, -0.33, 0], role: 'Hydrogen atom carrying a partial positive charge (δ+).' },
      { el: 'H', pos: [0.79, -0.33, 0], role: 'Second hydrogen atom enabling hydrogen bonding between water molecules.' }
    ],
    bonds: [
      { a: 0, b: 1, order: 1 },
      { a: 0, b: 2, order: 1 }
    ]
  },
  {
    id: 'co2',
    name: 'Carbon dioxide',
    formula: 'CO₂',
    weight: '44.01 g/mol',
    geometry: 'Linear (180°)',
    bondType: 'Covalent (Double)',
    description: 'Linear greenhouse gas and respiration product with two symmetric C=O double bonds.',
    atoms: [
      { el: 'C', pos: [0, 0, 0], role: 'sp-hybridized central carbon sharing four electron pairs.' },
      { el: 'O', pos: [-1.16, 0, 0], role: 'Terminal oxygen double-bonded to carbon.' },
      { el: 'O', pos: [1.16, 0, 0], role: 'Opposite oxygen canceling the dipole moment for overall nonpolarity.' }
    ],
    bonds: [
      { a: 0, b: 1, order: 2 },
      { a: 0, b: 2, order: 2 }
    ]
  },
  {
    id: 'o2',
    name: 'Oxygen',
    formula: 'O₂',
    weight: '32.00 g/mol',
    geometry: 'Linear (Diatomic)',
    bondType: 'Nonpolar Covalent (Double)',
    description: 'Diatomic gas essential for cellular respiration and combustion reactions.',
    atoms: [
      { el: 'O', pos: [-0.60, 0, 0], role: 'Oxygen atom sharing two pairs of electrons with its partner.' },
      { el: 'O', pos: [0.60, 0, 0], role: 'Paired oxygen atom forming a strong O=O double bond.' }
    ],
    bonds: [{ a: 0, b: 1, order: 2 }]
  },
  {
    id: 'h2',
    name: 'Hydrogen',
    formula: 'H₂',
    weight: '2.016 g/mol',
    geometry: 'Linear (Diatomic)',
    bondType: 'Nonpolar Covalent (Single)',
    description: 'Simplest and lightest diatomic molecule held together by a single shared electron pair.',
    atoms: [
      { el: 'H', pos: [-0.46, 0, 0], role: 'First hydrogen atom contributing one 1s electron.' },
      { el: 'H', pos: [0.46, 0, 0], role: 'Second hydrogen atom completing a stable 2-electron shell.' }
    ],
    bonds: [{ a: 0, b: 1, order: 1 }]
  },
  {
    id: 'ch4',
    name: 'Methane',
    formula: 'CH₄',
    weight: '16.04 g/mol',
    geometry: 'Tetrahedral (109.5°)',
    bondType: 'Nonpolar Covalent',
    description: 'Primary component of natural gas; four equivalent C–H bonds point to tetrahedron corners.',
    atoms: [
      { el: 'C', pos: [0, 0, 0], role: 'sp³-hybridized central carbon bonded symmetrically to four hydrogens.' },
      { el: 'H', pos: [0.63, 0.63, 0.63], role: 'Vertex hydrogen at 109.5° tetrahedral angle.' },
      { el: 'H', pos: [0.63, -0.63, -0.63], role: 'Vertex hydrogen at 109.5° tetrahedral angle.' },
      { el: 'H', pos: [-0.63, 0.63, -0.63], role: 'Vertex hydrogen at 109.5° tetrahedral angle.' },
      { el: 'H', pos: [-0.63, -0.63, 0.63], role: 'Vertex hydrogen at 109.5° tetrahedral angle.' }
    ],
    bonds: [
      { a: 0, b: 1, order: 1 },
      { a: 0, b: 2, order: 1 },
      { a: 0, b: 3, order: 1 },
      { a: 0, b: 4, order: 1 }
    ]
  },
  {
    id: 'nh3',
    name: 'Ammonia',
    formula: 'NH₃',
    weight: '17.031 g/mol',
    geometry: 'Trigonal Pyramidal (107°)',
    bondType: 'Polar Covalent',
    description: 'Pungent nitrogen hydride whose lone pair compresses the three N–H bonds into a pyramid.',
    atoms: [
      { el: 'N', pos: [0, 0.25, 0], role: 'Central nitrogen with one lone electron pair at the apex.' },
      { el: 'H', pos: [0.94, -0.14, 0], role: 'Base hydrogen bonded to nitrogen.' },
      { el: 'H', pos: [-0.47, -0.14, 0.81], role: 'Base hydrogen bonded to nitrogen.' },
      { el: 'H', pos: [-0.47, -0.14, -0.81], role: 'Base hydrogen bonded to nitrogen.' }
    ],
    bonds: [
      { a: 0, b: 1, order: 1 },
      { a: 0, b: 2, order: 1 },
      { a: 0, b: 3, order: 1 }
    ]
  },
  {
    id: 'n2',
    name: 'Nitrogen',
    formula: 'N₂',
    weight: '28.014 g/mol',
    geometry: 'Linear (Diatomic)',
    bondType: 'Nonpolar Covalent (Triple)',
    description: 'Makes up 78% of Earth’s atmosphere; locked by an ultra-strong N≡N triple bond.',
    atoms: [
      { el: 'N', pos: [-0.56, 0, 0], role: 'Nitrogen atom sharing three electron pairs.' },
      { el: 'N', pos: [0.56, 0, 0], role: 'Partner nitrogen atom completing the triple covalent bond.' }
    ],
    bonds: [{ a: 0, b: 1, order: 3 }]
  },
  {
    id: 'c6h12o6',
    name: 'Glucose',
    formula: 'C₆H₁₂O₆',
    weight: '180.16 g/mol',
    geometry: 'Pyranose Ring (3D Chair)',
    bondType: 'Polar Covalent',
    description: 'Primary cellular energy sugar produced during photosynthesis from CO₂ and H₂O.',
    atoms: glucose.atoms,
    bonds: glucose.bonds
  },
  {
    id: 'c2h5oh',
    name: 'Ethanol',
    formula: 'C₂H₅OH',
    weight: '46.07 g/mol',
    geometry: 'Tetrahedral + Bent -OH',
    bondType: 'Polar Covalent',
    description: 'Simple alcohol combining a nonpolar ethyl chain (C₂H₅–) with a polar hydroxyl (–OH) group.',
    atoms: [
      { el: 'C', pos: [-0.95, -0.12, 0], role: 'Methyl carbon (-CH₃) forming the nonpolar tail.' },
      { el: 'C', pos: [0.35, 0.42, 0], role: 'Methylene carbon (-CH₂-) bonded directly to oxygen.' },
      { el: 'O', pos: [1.38, -0.35, 0], role: 'Hydroxyl oxygen giving ethanol polarity and hydrogen bonding.' },
      { el: 'H', pos: [2.14, 0.14, 0], role: 'Hydroxyl hydrogen responsible for alcohol reactivity.' },
      { el: 'H', pos: [-1.68, 0.56, 0], role: 'Methyl hydrogen.' },
      { el: 'H', pos: [-1.08, -0.68, 0.78], role: 'Methyl hydrogen.' },
      { el: 'H', pos: [-1.08, -0.68, -0.78], role: 'Methyl hydrogen.' },
      { el: 'H', pos: [0.42, 1.02, 0.78], role: 'Methylene hydrogen.' },
      { el: 'H', pos: [0.42, 1.02, -0.78], role: 'Methylene hydrogen.' }
    ],
    bonds: [
      { a: 0, b: 1, order: 1 },
      { a: 1, b: 2, order: 1 },
      { a: 2, b: 3, order: 1 },
      { a: 0, b: 4, order: 1 },
      { a: 0, b: 5, order: 1 },
      { a: 0, b: 6, order: 1 },
      { a: 1, b: 7, order: 1 },
      { a: 1, b: 8, order: 1 }
    ]
  },
  {
    id: 'nacl',
    name: 'Sodium chloride',
    formula: 'NaCl',
    weight: '58.44 g/mol',
    geometry: 'Ionic Pair (Crystal Unit)',
    bondType: 'Ionic Bond',
    description: 'Common table salt formed by electrostatic attraction between Na⁺ cations and Cl⁻ anions.',
    atoms: [
      { el: 'Na', pos: [-0.72, 0, 0], role: 'Sodium cation (Na⁺) after transferring one electron to chlorine.' },
      { el: 'Cl', pos: [0.72, 0, 0], role: 'Chloride anion (Cl⁻) carrying a full negative charge.' }
    ],
    bonds: [{ a: 0, b: 1, order: 1, ionic: true }]
  },
  {
    id: 'o3',
    name: 'Ozone',
    formula: 'O₃',
    weight: '48.00 g/mol',
    geometry: 'Bent (116.8°)',
    bondType: 'Polar Covalent (Resonance)',
    description: 'Triatomic oxygen allotrope in Earth’s upper atmosphere that absorbs harmful ultraviolet radiation.',
    atoms: [
      { el: 'O', pos: [0, 0.28, 0], role: 'Central oxygen atom carrying a formal positive resonance character.' },
      { el: 'O', pos: [-0.98, -0.32, 0], role: 'Terminal oxygen sharing delocalized π-bond character.' },
      { el: 'O', pos: [0.98, -0.32, 0], role: 'Terminal oxygen completing the 116.8° bent ozone geometry.' }
    ],
    bonds: [
      { a: 0, b: 1, order: 2 },
      { a: 0, b: 2, order: 1 }
    ]
  },
  {
    id: 'so2',
    name: 'Sulfur dioxide',
    formula: 'SO₂',
    weight: '64.07 g/mol',
    geometry: 'Bent (119.0°)',
    bondType: 'Polar Covalent (Double)',
    description: 'Bent volcanic and industrial gas with a central sulfur atom double-bonded to two oxygens.',
    atoms: [
      { el: 'S', pos: [0, 0.28, 0], role: 'Central sulfur atom with one lone electron pair bending the molecule.' },
      { el: 'O', pos: [-1.08, -0.35, 0], role: 'Strongly electronegative terminal oxygen double-bonded to sulfur.' },
      { el: 'O', pos: [1.08, -0.35, 0], role: 'Second terminal oxygen creating a net polar dipole moment.' }
    ],
    bonds: [
      { a: 0, b: 1, order: 2 },
      { a: 0, b: 2, order: 2 }
    ]
  },
  {
    id: 'hcl',
    name: 'Hydrogen chloride',
    formula: 'HCl',
    weight: '36.46 g/mol',
    geometry: 'Linear (Diatomic)',
    bondType: 'Polar Covalent',
    description: 'Strongly polar diatomic molecule that forms hydrochloric acid when dissolved in water.',
    atoms: [
      { el: 'H', pos: [-0.64, 0, 0], role: 'Hydrogen atom carrying a partial positive charge (δ+).' },
      { el: 'Cl', pos: [0.54, 0, 0], role: 'Electronegative chlorine atom pulling bonding electrons toward itself (δ−).' }
    ],
    bonds: [{ a: 0, b: 1, order: 1 }]
  }
];

// Standalone atom entry used internally by Reaction 2 (C + O2 -> CO2)
export const CARBON_ATOM = {
  id: 'c',
  name: 'Carbon',
  formula: 'C',
  weight: '12.011 g/mol',
  geometry: 'Single Atom',
  bondType: 'Reactant Atom',
  description: 'Elemental carbon atom combining with oxygen to form carbon dioxide.',
  atoms: [{ el: 'C', pos: [0, 0, 0], role: 'Elemental carbon reactant.' }],
  bonds: []
};

export function getMoleculeById(id) {
  if (id === 'c') return CARBON_ATOM;
  return MOLECULES.find((m) => m.id === id) || MOLECULES[0];
}

export function getMoleculeAtomCounts(molecule) {
  const counts = {};
  for (const atom of molecule.atoms) {
    counts[atom.el] = (counts[atom.el] || 0) + 1;
  }
  return counts;
}

export function getBondSummaryText(molecule) {
  if (!molecule.bonds.length) return 'No covalent bonds';
  let single = 0, dbl = 0, triple = 0, ionic = 0;
  for (const b of molecule.bonds) {
    if (b.ionic) ionic++;
    else if (b.order === 3) triple++;
    else if (b.order === 2) dbl++;
    else single++;
  }
  const parts = [];
  if (ionic) parts.push(`${ionic} Ionic`);
  if (triple) parts.push(`${triple} Triple`);
  if (dbl) parts.push(`${dbl} Double`);
  if (single) parts.push(`${single} Single`);
  return parts.join(', ');
}

export function createBondMesh(p1, p2, bond) {
  const group = new THREE.Group();
  const dir = new THREE.Vector3().subVectors(p2, p1);
  const length = dir.length();
  if (length < 0.0001) return group;

  const mid = new THREE.Vector3().addVectors(p1, p2).multiplyScalar(0.5);
  const up = new THREE.Vector3(0, 1, 0);
  const normDir = dir.clone().normalize();
  const quat = new THREE.Quaternion().setFromUnitVectors(up, normDir);

  let ref = new THREE.Vector3(0, 0, 1);
  if (Math.abs(normDir.z) > 0.9) ref.set(1, 0, 0);
  const perp = new THREE.Vector3().crossVectors(normDir, ref).normalize();

  if (bond.ionic) {
    // Dashed glowing electrostatic attraction segments for ionic NaCl
    const segments = 5;
    const segLen = length / (segments * 1.8);
    const mat = new THREE.MeshStandardMaterial({
      color: 0xc084fc,
      emissive: 0x7e22ce,
      emissiveIntensity: 0.45,
      roughness: 0.3,
      transparent: true,
      opacity: 0.9
    });
    for (let i = 0; i < segments; i++) {
      const t = (i + 0.5) / segments;
      const pos = new THREE.Vector3().lerpVectors(p1, p2, t);
      const cyl = new THREE.Mesh(new THREE.CylinderGeometry(0.045, 0.045, segLen, 12), mat.clone());
      cyl.position.copy(pos);
      cyl.quaternion.copy(quat);
      group.add(cyl);
    }
    return group;
  }

  const order = bond.order || 1;
  const radius = order === 1 ? 0.075 : order === 2 ? 0.052 : 0.042;
  const spacing = order === 2 ? 0.11 : order === 3 ? 0.125 : 0;

  for (let i = 0; i < order; i++) {
    const offset = (i - (order - 1) * 0.5) * spacing;
    const mat = new THREE.MeshStandardMaterial({
      color: 0xcbd5e1,
      metalness: 0.2,
      roughness: 0.35,
      transparent: true,
      opacity: 1
    });
    const cyl = new THREE.Mesh(new THREE.CylinderGeometry(radius, radius, length, 14), mat);
    cyl.position.copy(mid).addScaledVector(perp, offset);
    cyl.quaternion.copy(quat);
    group.add(cyl);
  }
  return group;
}

export function buildMoleculeGroup(moleculeId, scaleFactor = 1) {
  const mol = getMoleculeById(moleculeId);
  const group = new THREE.Group();
  group.userData.moleculeId = mol.id;
  group.userData.atomMeshes = [];
  group.userData.bondGroups = [];

  const atomPositions = mol.atoms.map((a) => new THREE.Vector3(a.pos[0], a.pos[1], a.pos[2]));

  mol.bonds.forEach((bond) => {
    const bondGroup = createBondMesh(atomPositions[bond.a], atomPositions[bond.b], bond);
    bondGroup.userData.bond = bond;
    group.add(bondGroup);
    group.userData.bondGroups.push(bondGroup);
  });

  mol.atoms.forEach((atom, idx) => {
    const elInfo = ELEMENTS[atom.el];
    const geo = new THREE.SphereGeometry(elInfo.radius, 28, 20);
    const mat = new THREE.MeshStandardMaterial({
      color: elInfo.colorInt,
      roughness: 0.28,
      metalness: 0.12,
      transparent: true,
      opacity: 1
    });
    const mesh = new THREE.Mesh(geo, mat);
    mesh.position.copy(atomPositions[idx]);
    mesh.userData.atomInfo = {
      index: idx,
      element: elInfo,
      role: atom.role,
      molecule: mol
    };
    group.add(mesh);
    group.userData.atomMeshes.push(mesh);
  });

  group.scale.setScalar(scaleFactor);
  return group;
}
