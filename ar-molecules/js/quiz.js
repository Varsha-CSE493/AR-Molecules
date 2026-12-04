const QUESTIONS = [
  {
    category: 'Molecular Formulas',
    prompt: 'Which chemical formula represents Methane, a tetrahedral greenhouse gas?',
    options: ['CH₄', 'NH₃', 'CO₂', 'C₂H₅OH'],
    answerIndex: 0,
    explanation: 'Methane (CH₄) consists of 1 Carbon atom bonded symmetrically to 4 Hydrogen atoms at 109.5°.'
  },
  {
    category: 'Molecule Identification',
    prompt: 'In standard CPK atom colors, a bent molecule with one red sphere and two white spheres is:',
    options: ['Carbon dioxide (CO₂)', 'Water (H₂O)', 'Ammonia (NH₃)', 'Hydrogen chloride (HCl)'],
    answerIndex: 1,
    explanation: 'Oxygen is colored red and Hydrogen is white, forming Water (H₂O) at a 104.5° bent angle.'
  },
  {
    category: 'Atom Counting',
    prompt: 'How many total atoms are in one molecule of Glucose (C₆H₁₂O₆)?',
    options: ['12 atoms', '18 atoms', '24 atoms', '30 atoms'],
    answerIndex: 2,
    explanation: 'Glucose contains 6 Carbon + 12 Hydrogen + 6 Oxygen = 24 atoms in total.'
  },
  {
    category: 'Bond Identification',
    prompt: 'Which molecule is held together by an ultra-strong triple covalent bond (N≡N)?',
    options: ['Oxygen (O₂)', 'Hydrogen (H₂)', 'Nitrogen (N₂)', 'Sodium chloride (NaCl)'],
    answerIndex: 2,
    explanation: 'Diatomic Nitrogen (N₂) shares three pairs of valence electrons, creating a triple covalent bond.'
  },
  {
    category: 'Bond Types',
    prompt: 'What type of bond holds Sodium (Na⁺) and Chloride (Cl⁻) together in NaCl?',
    options: ['Triple covalent bond', 'Ionic bond', 'Metallic bond', 'Hydrogen bond'],
    answerIndex: 1,
    explanation: 'Sodium transfers an electron to Chlorine, forming oppositely charged ions held by an ionic bond.'
  },
  {
    category: 'Reaction Products',
    prompt: 'What are the products of complete Methane combustion (CH₄ + 2O₂ → ?)?',
    options: ['C + 2H₂O', 'CO₂ + 2H₂O', 'CO + H₂', 'C₂H₅OH + O₂'],
    answerIndex: 1,
    explanation: 'Complete combustion of hydrocarbons in oxygen yields Carbon Dioxide (CO₂) and Water (2H₂O).'
  },
  {
    category: 'Balancing Equations',
    prompt: 'In the balanced equation __ H₂ + O₂ → 2 H₂O, what coefficient belongs in front of H₂?',
    options: ['1', '2', '3', '4'],
    answerIndex: 1,
    explanation: '2 H₂ provides 4 Hydrogen atoms to match the 4 Hydrogen atoms inside 2 H₂O molecules.'
  },
  {
    category: 'Conservation of Mass',
    prompt: 'During Photosynthesis (6CO₂ + 6H₂O → C₆H₁₂O₆ + 6O₂), how many Oxygen atoms appear on each side?',
    options: ['6 Oxygen atoms', '12 Oxygen atoms', '18 Oxygen atoms', '24 Oxygen atoms'],
    answerIndex: 2,
    explanation: '6CO₂ contributes 12 O and 6H₂O contributes 6 O (18 total), matching 6 O in Glucose + 12 O in 6O₂.'
  }
];

export function initQuiz() {
  const container = document.getElementById('quiz-container');
  const liveScoreEl = document.getElementById('quiz-score-live');

  let index = 0;
  let score = 0;
  let answered = false;
  let history = [];

  function updateScorePill() {
    liveScoreEl.textContent = `${score} / ${QUESTIONS.length}`;
  }

  function renderQuestion() {
    updateScorePill();
    if (index >= QUESTIONS.length) {
      renderSummary();
      return;
    }

    const q = QUESTIONS[index];
    answered = false;

    container.innerHTML = `
      <div class="molecule-card-head">
        <span class="neon-badge">${q.category}</span>
        <span class="muted-text">Question ${index + 1} of ${QUESTIONS.length}</span>
      </div>
      <h3 class="mt-12">${q.prompt}</h3>
      <div class="quiz-options">
        ${q.options
          .map(
            (opt, optIdx) =>
              `<button class="quiz-option" data-opt="${optIdx}">${opt}</button>`
          )
          .join('')}
      </div>
      <div id="quiz-feedback" class="quiz-feedback hidden"></div>
      <div class="btn-row">
        <button id="quiz-next-btn" class="btn-primary hidden">
          ${index === QUESTIONS.length - 1 ? 'View Final Results' : 'Next Question'}
        </button>
      </div>
    `;

    const feedbackEl = document.getElementById('quiz-feedback');
    const nextBtn = document.getElementById('quiz-next-btn');

    container.querySelectorAll('.quiz-option').forEach((btn) => {
      btn.addEventListener('click', () => {
        if (answered) return;
        answered = true;
        const chosen = Number(btn.dataset.opt);
        const isCorrect = chosen === q.answerIndex;
        if (isCorrect) score++;
        history.push({ prompt: q.prompt, isCorrect });
        updateScorePill();

        container.querySelectorAll('.quiz-option').forEach((optBtn, idx) => {
          optBtn.disabled = true;
          if (idx === q.answerIndex) optBtn.classList.add('correct');
          else if (idx === chosen && !isCorrect) optBtn.classList.add('wrong');
        });

        feedbackEl.classList.remove('hidden');
        feedbackEl.innerHTML = `<strong>${isCorrect ? 'Correct!' : 'Incorrect.'}</strong> ${q.explanation}`;
        nextBtn.classList.remove('hidden');
      });
    });

    nextBtn.addEventListener('click', () => {
      index++;
      renderQuestion();
    });
  }

  function renderSummary() {
    const pct = Math.round((score / QUESTIONS.length) * 100);
    const wrong = QUESTIONS.length - score;
    container.innerHTML = `
      <span class="neon-badge">Quiz Complete</span>
      <h2 class="mt-12">Final Score: ${score} / ${QUESTIONS.length} (${pct}%)</h2>
      <p class="muted-text mt-12">Correct Answers: <strong>${score}</strong> • Wrong Answers: <strong>${wrong}</strong></p>
      <div class="conservation-list mt-16">
        ${history
          .map(
            (item, i) => `
            <div class="conservation-row">
              <span>Q${i + 1}: ${item.prompt}</span>
              <strong>${item.isCorrect ? '✓ Correct' : '✗ Wrong'}</strong>
            </div>`
          )
          .join('')}
      </div>
      <div class="btn-row mt-16">
        <button id="quiz-retry-btn" class="btn-primary">Retake Quiz</button>
      </div>
    `;

    document.getElementById('quiz-retry-btn').addEventListener('click', () => {
      index = 0;
      score = 0;
      history = [];
      renderQuestion();
    });
  }

  renderQuestion();
}
