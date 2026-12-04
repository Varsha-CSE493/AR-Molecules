import { MOLECULES, CARBON_ATOM, getMoleculeById } from './molecules.js';
import { REACTIONS, countElementsInList, findMatchingReactionByQuantities } from './reactions.js';

export function initReactionBuilder({ onOpenReactionLab, onOpenArReaction }) {
  const selectEl = document.getElementById('builder-molecule-select');
  const addBtn = document.getElementById('builder-add-btn');
  const clearBtn = document.getElementById('builder-clear-btn');
  const listEl = document.getElementById('builder-workspace-list');
  const presetsEl = document.getElementById('builder-presets');
  const resultBanner = document.getElementById('builder-result-banner');
  const comparisonEl = document.getElementById('builder-atom-comparison');
  const animateBtn = document.getElementById('builder-animate-btn');
  const arBtn = document.getElementById('builder-ar-btn');

  const allChoices = [...MOLECULES, CARBON_ATOM];
  selectEl.innerHTML = allChoices
    .map((m) => `<option value="${m.id}">${m.name} (${m.formula})</option>`)
    .join('');

  let workspace = { h2: 2, o2: 1 };
  let matchedReaction = null;

  presetsEl.innerHTML = REACTIONS.map(
    (r) => `<button class="rxn-pill" data-preset-id="${r.id}">${r.equation}</button>`
  ).join('');

  presetsEl.querySelectorAll('[data-preset-id]').forEach((btn) => {
    btn.addEventListener('click', () => {
      const rxn = REACTIONS.find((r) => r.id === btn.dataset.presetId);
      if (!rxn) return;
      workspace = {};
      for (const item of rxn.reactants) workspace[item.id] = item.count;
      render();
    });
  });

  addBtn.addEventListener('click', () => {
    const id = selectEl.value;
    workspace[id] = (workspace[id] || 0) + 1;
    render();
  });

  clearBtn.addEventListener('click', () => {
    workspace = {};
    render();
  });

  animateBtn.addEventListener('click', () => {
    if (matchedReaction) onOpenReactionLab(matchedReaction.id);
  });

  arBtn.addEventListener('click', () => {
    if (matchedReaction) onOpenArReaction(matchedReaction.id);
  });

  function render() {
    const entries = Object.entries(workspace).filter(([, qty]) => qty > 0);
    if (!entries.length) {
      listEl.innerHTML = `<p class="muted-text">No reactants added yet. Choose molecules above or load a preset.</p>`;
    } else {
      listEl.innerHTML = entries
        .map(([id, qty]) => {
          const mol = getMoleculeById(id);
          return `
          <div class="workspace-item">
            <div>
              <strong>${qty} × ${mol.formula}</strong>
              <span class="muted-text"> (${mol.name})</span>
            </div>
            <div class="qty-controls">
              <button class="btn-outline btn-xs" data-dec="${id}">−</button>
              <span>${qty}</span>
              <button class="btn-outline btn-xs" data-inc="${id}">+</button>
            </div>
          </div>`;
        })
        .join('');

      listEl.querySelectorAll('[data-inc]').forEach((b) => {
        b.addEventListener('click', () => {
          const id = b.dataset.inc;
          workspace[id] = (workspace[id] || 0) + 1;
          render();
        });
      });

      listEl.querySelectorAll('[data-dec]').forEach((b) => {
        b.addEventListener('click', () => {
          const id = b.dataset.dec;
          workspace[id] = Math.max(0, (workspace[id] || 0) - 1);
          if (workspace[id] === 0) delete workspace[id];
          render();
        });
      });
    }

    matchedReaction = findMatchingReactionByQuantities(workspace);
    const reactantList = entries.map(([id, count]) => ({ id, count }));
    const rCounts = countElementsInList(reactantList);

    if (matchedReaction) {
      resultBanner.className = 'builder-status valid';
      resultBanner.innerHTML = `
        <strong>Valid Balanced Reaction Matched: ${matchedReaction.title}</strong>
        <p class="equation-display mt-12">${matchedReaction.equation}</p>
        <p class="muted-text">${matchedReaction.explanation}</p>
      `;
      animateBtn.disabled = false;
      arBtn.disabled = false;

      const pCounts = countElementsInList(matchedReaction.products);
      comparisonEl.innerHTML = Object.keys(rCounts)
        .map(
          (el) => `
          <div class="conservation-row">
            <span>Element <strong>${el}</strong></span>
            <span>Reactants: <strong>${rCounts[el]}</strong> → Products: <strong>${pCounts[el]}</strong> (Conserved ✓)</span>
          </div>`
        )
        .join('');
    } else {
      resultBanner.className = 'builder-status invalid';
      resultBanner.innerHTML = entries.length
        ? `<strong>Unsupported Combination</strong>
           <p class="muted-text">This reactant combination/ratio is not available in the educational reaction library. Adjust quantities or pick a supported balanced reaction preset.</p>`
        : `<strong>Waiting for Reactants</strong>
           <p class="muted-text">Add reactants on the left to analyze stoichiometry and atom conservation.</p>`;
      animateBtn.disabled = true;
      arBtn.disabled = true;

      comparisonEl.innerHTML = Object.keys(rCounts).length
        ? Object.entries(rCounts)
            .map(
              ([el, count]) => `
              <div class="conservation-row">
                <span>Reactant element <strong>${el}</strong></span>
                <span>${count} atom(s)</span>
              </div>`
            )
            .join('')
        : '';
    }
  }

  render();
}
