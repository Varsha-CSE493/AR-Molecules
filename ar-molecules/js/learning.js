const CONCEPTS = [
  {
    title: 'What is an Atom?',
    summary:
      'An atom is the smallest unit of an element that retains its chemical properties, composed of a nucleus (protons + neutrons) surrounded by electrons.',
    example: 'Example: A Hydrogen atom (H) has 1 proton and 1 electron; Oxygen (O) has 8 protons.'
  },
  {
    title: 'What is a Molecule?',
    summary:
      'A molecule forms when two or more atoms chemically bond together in a definite 3D geometry.',
    example: 'Example: H₂O combines 2 Hydrogen atoms and 1 Oxygen atom at a 104.5° bent angle.'
  },
  {
    title: 'What is a Chemical Bond?',
    summary:
      'A chemical bond is the lasting electrostatic attraction between atoms that enables molecules and crystals to form.',
    example: 'Example: Bonds store chemical energy; breaking old bonds and forming new ones drives reactions.'
  },
  {
    title: 'Covalent Bonds',
    summary:
      'Covalent bonds form when nonmetal atoms share one, two, or three pairs of valence electrons (single, double, or triple bonds).',
    example: 'Example: CO₂ uses two C=O double bonds; N₂ uses a strong N≡N triple bond.'
  },
  {
    title: 'Ionic Bonds',
    summary:
      'Ionic bonds occur when one atom transfers electrons to another, creating oppositely charged ions that attract each other.',
    example: 'Example: In NaCl, Sodium (Na⁺) transfers an electron to Chlorine (Cl⁻).'
  },
  {
    title: 'Reactants',
    summary:
      'Reactants are the starting substances present before a chemical reaction begins, written on the left side of an equation.',
    example: 'Example: In 2H₂ + O₂ → 2H₂O, Hydrogen (H₂) and Oxygen (O₂) are the reactants.'
  },
  {
    title: 'Products',
    summary:
      'Products are the new substances formed after reactant bonds break and atoms rearrange, written on the right side.',
    example: 'Example: Glucose (C₆H₁₂O₆) and Oxygen (O₂) are the products of Photosynthesis.'
  },
  {
    title: 'Balanced Chemical Equation',
    summary:
      'A balanced equation uses coefficients so that the exact same number of atoms of every element appears on both sides.',
    example: 'Example: CH₄ + 2O₂ → CO₂ + 2H₂O has 1 C, 4 H, and 4 O on each side.'
  },
  {
    title: 'Conservation of Mass',
    summary:
      'Matter is neither created nor destroyed in chemical reactions—atoms only rearrange into new bonding arrangements.',
    example: 'Example: Photosynthesis rearranges 6 C, 12 H, and 18 O atoms without losing a single atom.'
  }
];

export function initLearningCenter() {
  const grid = document.getElementById('learning-grid');
  grid.innerHTML = CONCEPTS.map(
    (item) => `
    <article class="glass-panel learning-card">
      <h3>${item.title}</h3>
      <p class="muted-text">${item.summary}</p>
      <div class="learning-example">${item.example}</div>
    </article>`
  ).join('');
}
