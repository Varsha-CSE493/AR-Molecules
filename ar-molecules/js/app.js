import * as THREE from 'three';
import { OrbitControls } from 'three/addons/controls/OrbitControls.js';
import {
  MOLECULES,
  ELEMENTS,
  buildMoleculeGroup,
  getMoleculeById,
  getMoleculeAtomCounts,
  getBondSummaryText
} from './molecules.js';
import { REACTIONS, getReactionById, countElementsInList } from './reactions.js';
import { ANIMATION_STAGES, ReactionAnimator } from './reaction-animation.js';
import { ArLaboratoryController, checkWebXRSupport } from './ar.js';
import { initMoleculeLibrary } from './molecule-library.js';
import { initReactionBuilder } from './reaction-builder.js';
import { initLearningCenter } from './learning.js';
import { initQuiz } from './quiz.js';

function createThreeStage(containerEl, initialCamZ = 3.6) {
  const scene = new THREE.Scene();
  const camera = new THREE.PerspectiveCamera(45, 1, 0.1, 100);
  camera.position.set(0, 0.4, initialCamZ);

  const renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
  renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
  containerEl.appendChild(renderer.domElement);

  const controls = new OrbitControls(camera, renderer.domElement);
  controls.enableDamping = true;
  controls.dampingFactor = 0.08;
  controls.minDistance = 1.4;
  controls.maxDistance = 12;

  scene.add(new THREE.AmbientLight(0xffffff, 0.78));
  const keyLight = new THREE.DirectionalLight(0xffffff, 1.35);
  keyLight.position.set(3, 5, 4);
  const rimLight = new THREE.DirectionalLight(0x22d3ee, 0.5);
  rimLight.position.set(-4, -2, -3);
  scene.add(keyLight, rimLight);

  function resize() {
    const w = containerEl.clientWidth || 400;
    const h = containerEl.clientHeight || 320;
    camera.aspect = w / h;
    camera.updateProjectionMatrix();
    renderer.setSize(w, h);
  }

  return { scene, camera, renderer, controls, resize };
}

class MoleculeExplorerController {
  constructor(onOpenAr) {
    this.onOpenAr = onOpenAr;
    this.container = document.getElementById('explorer-canvas-container');
    this.selectEl = document.getElementById('explorer-molecule-select');
    this.autoRotateBtn = document.getElementById('explorer-autorotate-btn');
    this.inspectorText = document.getElementById('atom-inspector-text');

    this.stage = createThreeStage(this.container, 3.8);
    this.stage.controls.autoRotate = true;
    this.stage.controls.autoRotateSpeed = 1.4;

    this.activeGroup = null;
    this.highlightHalo = new THREE.Mesh(
      new THREE.SphereGeometry(0.55, 24, 18),
      new THREE.MeshBasicMaterial({ color: 0x22d3ee, wireframe: true, transparent: true, opacity: 0.75 })
    );
    this.highlightHalo.visible = false;
    this.stage.scene.add(this.highlightHalo);

    this.raycaster = new THREE.Raycaster();
    this.pointer = new THREE.Vector2();
    this.pointerDownPos = { x: 0, y: 0 };

    this.selectEl.innerHTML = MOLECULES.map(
      (m) => `<option value="${m.id}">${m.name} (${m.formula})</option>`
    ).join('');

    this.selectEl.addEventListener('change', () => this.loadMolecule(this.selectEl.value));
    this.autoRotateBtn.addEventListener('click', () => {
      this.stage.controls.autoRotate = !this.stage.controls.autoRotate;
      this.autoRotateBtn.textContent = `Auto-Rotate: ${this.stage.controls.autoRotate ? 'ON' : 'OFF'}`;
    });
    document.getElementById('explorer-reset-view-btn').addEventListener('click', () => {
      this.stage.camera.position.set(0, 0.4, 3.8);
      this.stage.controls.target.set(0, 0, 0);
      this.stage.controls.update();
    });
    document.getElementById('explorer-send-ar-btn').addEventListener('click', () => {
      this.onOpenAr(this.selectEl.value);
    });

    const dom = this.stage.renderer.domElement;
    dom.addEventListener('pointerdown', (e) => {
      this.pointerDownPos = { x: e.clientX, y: e.clientY };
    });
    dom.addEventListener('pointerup', (e) => {
      if (Math.hypot(e.clientX - this.pointerDownPos.x, e.clientY - this.pointerDownPos.y) > 5) return;
      if (!this.activeGroup) return;

      const rect = dom.getBoundingClientRect();
      this.pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
      this.pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
      this.raycaster.setFromCamera(this.pointer, this.stage.camera);

      const hits = this.raycaster.intersectObjects(this.activeGroup.userData.atomMeshes, false);
      if (hits.length > 0) {
        const mesh = hits[0].object;
        this.highlightAtom(mesh);
      }
    });

    this.loadMolecule('h2o');
  }

  loadMolecule(id) {
    this.selectEl.value = id;
    if (this.activeGroup) this.stage.scene.remove(this.activeGroup);
    this.highlightHalo.visible = false;

    const mol = getMoleculeById(id);
    const scale = id === 'c6h12o6' ? 0.65 : 1.0;
    this.activeGroup = buildMoleculeGroup(id, scale);
    this.stage.scene.add(this.activeGroup);

    document.getElementById('explorer-formula').textContent = mol.formula;
    document.getElementById('explorer-name').textContent = mol.name;
    document.getElementById('explorer-description').textContent = mol.description;
    document.getElementById('explorer-weight').textContent = mol.weight;
    document.getElementById('explorer-geometry').textContent = mol.geometry;
    document.getElementById('explorer-bond-type').textContent = mol.bondType;
    document.getElementById('explorer-bond-count').textContent = getBondSummaryText(mol);

    const counts = getMoleculeAtomCounts(mol);
    document.getElementById('explorer-atom-counts').innerHTML = Object.entries(counts)
      .map(
        ([sym, count]) => `
        <span class="atom-chip">
          <span class="element-swatch" style="background:${ELEMENTS[sym].colorHex}"></span>
          <strong>${ELEMENTS[sym].name} (${sym})</strong>: ${count}
        </span>`
      )
      .join('');

    this.inspectorText.textContent =
      'Tap any 3D atom sphere in the viewer to highlight it and inspect its element properties and chemical role.';
  }

  highlightAtom(mesh) {
    const info = mesh.userData.atomInfo;
    const worldPos = new THREE.Vector3();
    mesh.getWorldPosition(worldPos);
    this.highlightHalo.position.copy(worldPos);
    const haloScale = (info.element.radius * 1.45 * this.activeGroup.scale.x) / 0.55;
    this.highlightHalo.scale.setScalar(haloScale);
    this.highlightHalo.visible = true;

    this.inspectorText.innerHTML = `
      <strong>${info.element.name} (${info.element.symbol})</strong> — Atomic #${info.element.atomicNumber}, Mass ${info.element.atomicMass} u<br/>
      <span class="mini-label">Role in ${info.molecule.name}:</span> ${info.role}<br/>
      <span class="mini-label">Element Trait:</span> ${info.element.roleSummary}
    `;
  }

  update() {
    this.stage.controls.update();
    if (this.highlightHalo.visible) {
      this.highlightHalo.rotation.y += 0.02;
    }
    this.stage.renderer.render(this.stage.scene, this.stage.camera);
  }
}

class ReactionLabController {
  constructor() {
    this.container = document.getElementById('reaction-canvas-container');
    this.stage = createThreeStage(this.container, 6.2);
    this.stage.camera.position.set(0, 0.6, 6.2);

    this.reactionRoot = new THREE.Group();
    this.stage.scene.add(this.reactionRoot);

    this.pillsEl = document.getElementById('reaction-pills');
    this.timelineEl = document.getElementById('reaction-timeline');
    this.stageLabelEl = document.getElementById('reaction-stage-label');
    this.progressPctEl = document.getElementById('reaction-progress-pct');
    this.stageDotsEl = document.getElementById('reaction-stage-dots');
    this.chartInstance = null;

    this.stageDotsEl.innerHTML = ANIMATION_STAGES.map(() => '<span class="stage-dot"></span>').join('');

    this.animator = new ReactionAnimator(this.reactionRoot, (progress, stageIdx) => {
      this.timelineEl.value = Math.round(progress * 1000);
      this.stageLabelEl.textContent = ANIMATION_STAGES[stageIdx];
      this.progressPctEl.textContent = `${Math.round(progress * 100)}%`;
      const dots = this.stageDotsEl.querySelectorAll('.stage-dot');
      dots.forEach((dot, idx) => dot.classList.toggle('done', idx <= stageIdx));
    });

    this.pillsEl.innerHTML = REACTIONS.map(
      (r) => `<button class="rxn-pill" data-rxn-id="${r.id}">${r.title}</button>`
    ).join('');

    this.pillsEl.querySelectorAll('[data-rxn-id]').forEach((btn) => {
      btn.addEventListener('click', () => this.loadReaction(btn.dataset.rxnId));
    });

    document.getElementById('rxn-play-btn').addEventListener('click', () => this.animator.play());
    document.getElementById('rxn-pause-btn').addEventListener('click', () => this.animator.pause());
    document.getElementById('rxn-resume-btn').addEventListener('click', () => this.animator.resume());
    document.getElementById('rxn-restart-btn').addEventListener('click', () => this.animator.restart());
    document.getElementById('rxn-speed-select').addEventListener('change', (e) => {
      this.animator.setSpeed(Number(e.target.value));
    });
    this.timelineEl.addEventListener('input', (e) => {
      this.animator.pause();
      this.animator.seek(Number(e.target.value) / 1000);
    });

    this.loadReaction(REACTIONS[0].id);
  }

  loadReaction(id) {
    const rxn = getReactionById(id);
    this.pillsEl.querySelectorAll('.rxn-pill').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.rxnId === rxn.id);
    });

    document.getElementById('reaction-equation-text').textContent = rxn.equation;
    document.getElementById('reaction-energy-badge').textContent = rxn.energyLabel;
    document.getElementById('reaction-title').textContent = rxn.title;
    document.getElementById('reaction-explanation').textContent = rxn.explanation;

    const rCounts = countElementsInList(rxn.reactants);
    const pCounts = countElementsInList(rxn.products);
    const elements = Object.keys(rCounts);

    document.getElementById('reaction-conservation-list').innerHTML = elements
      .map(
        (el) => `
        <div class="conservation-row">
          <span><strong>${ELEMENTS[el].name} (${el})</strong></span>
          <span>Reactants: ${rCounts[el]} = Products: ${pCounts[el]} ✓</span>
        </div>`
      )
      .join('');

    this.updateChart(elements, rCounts, pCounts);
    this.animator.loadReaction(rxn, rxn.isPhotosynthesis ? 0.85 : 1.0);
  }

  updateChart(elements, rCounts, pCounts) {
    const canvas = document.getElementById('reaction-chart');
    if (!canvas || typeof window.Chart === 'undefined') return;
    if (this.chartInstance) this.chartInstance.destroy();

    this.chartInstance = new window.Chart(canvas, {
      type: 'bar',
      data: {
        labels: elements,
        datasets: [
          {
            label: 'Reactant Atoms',
            data: elements.map((el) => rCounts[el] || 0),
            backgroundColor: 'rgba(34, 211, 238, 0.72)'
          },
          {
            label: 'Product Atoms',
            data: elements.map((el) => pCounts[el] || 0),
            backgroundColor: 'rgba(168, 85, 247, 0.72)'
          }
        ]
      },
      options: {
        responsive: true,
        maintainAspectRatio: false,
        plugins: {
          legend: { labels: { color: '#cbd5e1', font: { size: 11 } } }
        },
        scales: {
          x: { ticks: { color: '#cbd5e1' }, grid: { color: 'rgba(255,255,255,0.06)' } },
          y: { beginAtZero: true, ticks: { color: '#cbd5e1', stepSize: 2 }, grid: { color: 'rgba(255,255,255,0.08)' } }
        }
      }
    });
  }

  update(dt) {
    this.stage.controls.update();
    this.animator.update(dt);
    this.stage.renderer.render(this.stage.scene, this.stage.camera);
  }
}

document.addEventListener('DOMContentLoaded', async () => {
  const navButtons = document.querySelectorAll('[data-nav]');
  const sections = document.querySelectorAll('.page-section');
  const mainNav = document.getElementById('main-nav');
  const mobileMenuBtn = document.getElementById('mobile-menu-btn');

  // Home hero 3D water preview
  const heroContainer = document.getElementById('home-hero-canvas');
  const heroStage = createThreeStage(heroContainer, 2.7);
  heroStage.controls.autoRotate = true;
  heroStage.controls.autoRotateSpeed = 2.0;
  heroStage.scene.add(buildMoleculeGroup('h2o', 1.05));

  const arLab = new ArLaboratoryController();
  const explorer = new MoleculeExplorerController((molId) => {
    arLab.setMoleculeSelection(molId);
    navigateTo('ar-lab');
  });
  const reactionLab = new ReactionLabController();

  initMoleculeLibrary({
    onOpenExplorer: (molId) => {
      explorer.loadMolecule(molId);
      navigateTo('explorer');
    },
    onOpenAr: (molId) => {
      arLab.setMoleculeSelection(molId);
      navigateTo('ar-lab');
    }
  });

  initReactionBuilder({
    onOpenReactionLab: (rxnId) => {
      reactionLab.loadReaction(rxnId);
      reactionLab.animator.restart();
      navigateTo('reactions');
    },
    onOpenArReaction: (rxnId) => {
      arLab.setReactionSelection(rxnId);
      navigateTo('ar-lab');
      setTimeout(() => arLab.triggerReactionInAr(), 350);
    }
  });

  initLearningCenter();
  initQuiz();

  let currentSection = 'home';

  function navigateTo(sectionId) {
    if (currentSection === 'ar-lab' && sectionId !== 'ar-lab') {
      arLab.leaveLab();
    }

    currentSection = sectionId;
    sections.forEach((sec) => sec.classList.toggle('active', sec.id === `section-${sectionId}`));
    document.querySelectorAll('.nav-btn').forEach((btn) => {
      btn.classList.toggle('active', btn.dataset.nav === sectionId);
    });
    mainNav.classList.remove('open');

    requestAnimationFrame(() => {
      if (sectionId === 'home') heroStage.resize();
      if (sectionId === 'explorer') explorer.stage.resize();
      if (sectionId === 'reactions') reactionLab.stage.resize();
      if (sectionId === 'ar-lab') arLab.enterLab();
    });
  }

  navButtons.forEach((btn) => {
    btn.addEventListener('click', () => navigateTo(btn.dataset.nav));
  });

  mobileMenuBtn.addEventListener('click', () => {
    mainNav.classList.toggle('open');
  });

  const compatBanner = document.getElementById('home-compat-banner');
  const xrInfo = await checkWebXRSupport();
  compatBanner.textContent = xrInfo.supported
    ? '✓ WebXR Markerless AR Supported on this device'
    : 'ℹ ' + xrInfo.reason;

  window.addEventListener('resize', () => {
    heroStage.resize();
    explorer.stage.resize();
    reactionLab.stage.resize();
    if (currentSection === 'ar-lab') arLab.resize();
  });

  heroStage.resize();
  const clock = new THREE.Clock();
  function animateStages() {
    requestAnimationFrame(animateStages);
    const dt = Math.min(0.05, clock.getDelta());
    if (currentSection === 'home') {
      heroStage.controls.update();
      heroStage.renderer.render(heroStage.scene, heroStage.camera);
    } else if (currentSection === 'explorer') {
      explorer.update();
    } else if (currentSection === 'reactions') {
      reactionLab.update(dt);
    }
  }
  animateStages();
});
