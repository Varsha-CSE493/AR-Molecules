import { ELEMENTS, MOLECULES, getBondSummaryText } from './molecules.js';

export function initMoleculeLibrary({ onOpenExplorer, onOpenAr }) {
  const legendEl = document.getElementById('global-element-legend');
  const gridEl = document.getElementById('library-grid');
  const searchEl = document.getElementById('library-search');

  if (legendEl) {
    legendEl.innerHTML = Object.values(ELEMENTS)
      .map(
        (el) => `
        <span class="legend-item">
          <span class="element-swatch" style="background:${el.colorHex}"></span>
          <strong>${el.symbol}</strong> ${el.name}
        </span>`
      )
      .join('');
  }

  function renderCards(query = '') {
    const q = query.trim().toLowerCase();
    const filtered = MOLECULES.filter(
      (m) =>
        m.name.toLowerCase().includes(q) ||
        m.formula.toLowerCase().includes(q) ||
        m.geometry.toLowerCase().includes(q) ||
        m.bondType.toLowerCase().includes(q)
    );

    if (!filtered.length) {
      gridEl.innerHTML = `<div class="glass-panel molecule-card"><p class="muted-text">No molecules matched "${query}".</p></div>`;
      return;
    }

    gridEl.innerHTML = filtered
      .map((mol) => {
        const uniqueEls = [...new Set(mol.atoms.map((a) => a.el))];
        const swatches = uniqueEls
          .map(
            (sym) =>
              `<span class="element-swatch" title="${ELEMENTS[sym].name}" style="background:${ELEMENTS[sym].colorHex}"></span>`
          )
          .join('');
        return `
        <article class="glass-panel molecule-card">
          <div class="molecule-card-head">
            <span class="formula-pill">${mol.formula}</span>
            <div class="chip-list">${swatches}</div>
          </div>
          <h3>${mol.name}</h3>
          <p class="muted-text">${mol.description}</p>
          <div class="metrics-grid">
            <div class="metric-box">
              <span class="metric-label">Weight</span>
              <strong>${mol.weight}</strong>
            </div>
            <div class="metric-box">
              <span class="metric-label">Geometry</span>
              <strong>${mol.geometry}</strong>
            </div>
          </div>
          <p class="mini-label">Bonds: ${getBondSummaryText(mol)} (${mol.bondType})</p>
          <div class="btn-row">
            <button class="btn-primary btn-sm" data-explore-id="${mol.id}">Explore 3D</button>
            <button class="btn-purple btn-sm" data-ar-id="${mol.id}">Place in AR</button>
          </div>
        </article>`;
      })
      .join('');

    gridEl.querySelectorAll('[data-explore-id]').forEach((btn) => {
      btn.addEventListener('click', () => onOpenExplorer(btn.dataset.exploreId));
    });
    gridEl.querySelectorAll('[data-ar-id]').forEach((btn) => {
      btn.addEventListener('click', () => onOpenAr(btn.dataset.arId));
    });
  }

  searchEl?.addEventListener('input', (e) => renderCards(e.target.value));
  renderCards();
}
