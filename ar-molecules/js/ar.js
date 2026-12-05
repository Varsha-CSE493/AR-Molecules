import * as THREE from 'three';
import { MOLECULES, buildMoleculeGroup, getMoleculeById } from './molecules.js';
import { REACTIONS, getReactionById, findMatchingReactionByQuantities } from './reactions.js';
import { ReactionAnimator } from './reaction-animation.js';
import { CameraController } from './camera.js';

export async function checkWebXRSupport() {
  if (!('xr' in navigator) || !navigator.xr) {
    return { supported: false, reason: 'WebXR Device API not available in this browser.' };
  }
  try {
    const arSupported = await navigator.xr.isSessionSupported('immersive-ar');
    return {
      supported: arSupported,
      reason: arSupported
        ? 'WebXR immersive-ar with hit-test is supported on this device.'
        : 'Device/browser does not support WebXR immersive-ar; camera fallback mode will be used.'
    };
  } catch (err) {
    return { supported: false, reason: 'Unable to query WebXR support; using camera fallback.' };
  }
}

export class ArLaboratoryController {
  constructor() {
    this.container = document.getElementById('ar-webgl-container');
    this.videoEl = document.getElementById('ar-camera-video');
    this.cameraCtrl = new CameraController(this.videoEl);

    this.modeBadge = document.getElementById('ar-mode-badge');
    this.surfaceHint = document.getElementById('ar-surface-hint');
    this.permissionCard = document.getElementById('ar-permission-card');
    this.permissionMsg = document.getElementById('ar-permission-msg');
    this.switchCamBtn = document.getElementById('ar-switch-cam-btn');
    this.moleculeSelect = document.getElementById('ar-molecule-select');
    this.reactionSelect = document.getElementById('ar-reaction-select');
    this.placedCountEl = document.getElementById('ar-placed-count');
    this.reactionStatusEl = document.getElementById('ar-reaction-status');

    this.placedObjects = [];
    this.selectedPlaced = null;
    this.xrSession = null;
    this.xrHitTestSource = null;
    this.xrReferenceSpace = null;
    this.xrViewerSpace = null;
    this.inXrMode = false;
    this.active = false;

    this.scene = new THREE.Scene();
    this.camera = new THREE.PerspectiveCamera(60, 1, 0.02, 40);
    this.camera.position.set(0, 0.25, 2.2);

    this.renderer = new THREE.WebGLRenderer({ antialias: true, alpha: true });
    this.renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    this.renderer.xr.enabled = true;
    this.renderer.setClearColor(0x000000, 0);
    this.container.appendChild(this.renderer.domElement);

    const ambient = new THREE.AmbientLight(0xffffff, 0.85);
    const dir = new THREE.DirectionalLight(0xffffff, 1.35);
    dir.position.set(2, 4, 3);
    const rim = new THREE.DirectionalLight(0x22d3ee, 0.45);
    rim.position.set(-2, -1, -2);
    this.scene.add(ambient, dir, rim);

    // Markerless surface placement reticle
    this.reticle = new THREE.Mesh(
      new THREE.RingGeometry(0.08, 0.11, 32).rotateX(-Math.PI / 2),
      new THREE.MeshBasicMaterial({ color: 0x22d3ee, side: THREE.DoubleSide })
    );
    this.reticle.matrixAutoUpdate = false;
    this.reticle.visible = false;
    this.scene.add(this.reticle);

    // Reaction stage group inside AR world
    this.arReactionGroup = new THREE.Group();
    this.scene.add(this.arReactionGroup);
    this.arReactionAnimator = new ReactionAnimator(this.arReactionGroup, (progress, stageIdx, playing) => {
      if (playing && this.arReactionAnimator.reaction) {
        this.reactionStatusEl.textContent = `AR Reaction: ${this.arReactionAnimator.reaction.equation} (${Math.round(progress * 100)}%)`;
      } else if (progress >= 1 && this.arReactionAnimator.reaction) {
        this.reactionStatusEl.textContent = `Reaction complete: ${this.arReactionAnimator.reaction.equation}`;
      }
    });

    this.raycaster = new THREE.Raycaster();
    this.pointer = new THREE.Vector2();
    this.dragging = false;
    this.dragMoved = false;
    this.prevPointer = { x: 0, y: 0 };
    this.pinchDist = null;
    this.clock = new THREE.Clock();

    this.populateDropdowns();
    this.bindUi();
    this.bindPointerInteractions();
  }

  populateDropdowns() {
    this.moleculeSelect.innerHTML = MOLECULES.map(
      (m) => `<option value="${m.id}">${m.name} (${m.formula})</option>`
    ).join('');

    this.reactionSelect.innerHTML = REACTIONS.map(
      (r) => `<option value="${r.id}">${r.title}: ${r.equation}</option>`
    ).join('');
  }

  setMoleculeSelection(molId) {
    if (this.moleculeSelect) this.moleculeSelect.value = molId;
  }

  setReactionSelection(rxnId) {
    if (this.reactionSelect) this.reactionSelect.value = rxnId;
  }

  bindUi() {
    document.getElementById('ar-start-xr-btn').addEventListener('click', () => this.startMarkerlessXr());
    document.getElementById('ar-fallback-cam-btn').addEventListener('click', () => this.startCameraFallback());
    this.switchCamBtn?.addEventListener('click', () => this.handleSwitchCamera());
    document.getElementById('ar-retry-camera-btn').addEventListener('click', () => this.startCameraFallback());
    document.getElementById('ar-dark-mode-btn').addEventListener('click', () => {
      this.permissionCard.classList.add('hidden');
      this.setModeBadge('3D Lab Mode (No Camera)', true);
      this.surfaceHint.textContent = 'Tap anywhere or click "Place Molecule" to add molecules in 3D space.';
    });

    document.getElementById('ar-place-btn').addEventListener('click', () => {
      this.placeMoleculeAtReticleOrDefault();
    });

    document.getElementById('ar-clear-btn').addEventListener('click', () => {
      this.clearAllPlaced();
    });

    document.getElementById('ar-scale-up-btn').addEventListener('click', () => this.scaleSelected(1.2));
    document.getElementById('ar-scale-down-btn').addEventListener('click', () => this.scaleSelected(0.83));
    document.getElementById('ar-rotate-left-btn').addEventListener('click', () => this.rotateSelected(-0.35));
    document.getElementById('ar-rotate-right-btn').addEventListener('click', () => this.rotateSelected(0.35));
    document.getElementById('ar-delete-selected-btn').addEventListener('click', () => this.removeSelected());

    document.getElementById('ar-trigger-reaction-btn').addEventListener('click', () => {
      this.triggerReactionInAr();
    });
  }

  bindPointerInteractions() {
    const dom = this.renderer.domElement;

    dom.addEventListener('pointerdown', (e) => {
      if (this.inXrMode) return;
      this.dragging = true;
      this.dragMoved = false;
      this.prevPointer = { x: e.clientX, y: e.clientY };
    });

    dom.addEventListener('pointermove', (e) => {
      if (!this.dragging || this.inXrMode) return;
      const dx = e.clientX - this.prevPointer.x;
      const dy = e.clientY - this.prevPointer.y;
      if (Math.hypot(dx, dy) > 4) this.dragMoved = true;
      this.prevPointer = { x: e.clientX, y: e.clientY };

      if (this.selectedPlaced) {
        this.selectedPlaced.position.x += dx * 0.004;
        this.selectedPlaced.position.y -= dy * 0.004;
      }
    });

    dom.addEventListener('pointerup', (e) => {
      if (this.inXrMode) return;
      const wasTap = !this.dragMoved;
      this.dragging = false;
      if (!wasTap) return;

      const rect = dom.getBoundingClientRect();
      this.pointer.x = ((e.clientX - rect.left) / rect.width) * 2 - 1;
      this.pointer.y = -((e.clientY - rect.top) / rect.height) * 2 + 1;
      this.raycaster.setFromCamera(this.pointer, this.camera);

      // Check if user tapped an existing placed molecule
      const hits = this.raycaster.intersectObjects(this.placedObjects, true);
      if (hits.length > 0) {
        let root = hits[0].object;
        while (root.parent && !this.placedObjects.includes(root)) {
          root = root.parent;
        }
        if (this.placedObjects.includes(root)) {
          this.selectPlaced(root);
          return;
        }
      }

      // Otherwise place new molecule at raycast plane z = 0
      const targetPos = new THREE.Vector3();
      const plane = new THREE.Plane(new THREE.Vector3(0, 0, 1), 0);
      this.raycaster.ray.intersectPlane(plane, targetPos);
      if (targetPos) {
        this.placeMoleculeAtPosition(targetPos);
      }
    });

    dom.addEventListener('wheel', (e) => {
      if (this.inXrMode || !this.selectedPlaced) return;
      e.preventDefault();
      this.scaleSelected(e.deltaY < 0 ? 1.08 : 0.92);
    }, { passive: false });

    dom.addEventListener('touchmove', (e) => {
      if (this.inXrMode || e.touches.length !== 2 || !this.selectedPlaced) return;
      const d = Math.hypot(
        e.touches[0].clientX - e.touches[1].clientX,
        e.touches[0].clientY - e.touches[1].clientY
      );
      if (this.pinchDist !== null) {
        this.scaleSelected(d / this.pinchDist);
      }
      this.pinchDist = d;
    }, { passive: true });

    dom.addEventListener('touchend', () => {
      this.pinchDist = null;
    });
  }

  async enterLab() {
    this.active = true;
    this.resize();
    this.startRenderLoop();

    const xrStatus = await checkWebXRSupport();
    const xrBtn = document.getElementById('ar-start-xr-btn');
    if (xrStatus.supported) {
      xrBtn.disabled = false;
      this.setModeBadge('WebXR AR Supported', false);
      this.surfaceHint.textContent = 'Tap "Start Markerless AR" for surface hit-testing, or use Camera Mode.';
    } else {
      xrBtn.disabled = true;
      this.setModeBadge('Camera Fallback Mode (Not Tracked Spatial AR)', true);
      this.surfaceHint.textContent = xrStatus.reason;
    }

    await this.startCameraFallback();
  }

  leaveLab() {
    this.active = false;
    if (this.xrSession) {
      this.xrSession.end().catch(() => {});
      this.xrSession = null;
    }
    this.cameraCtrl.stopCamera();
    this.renderer.setAnimationLoop(null);
  }

  async startCameraFallback() {
    if (this.xrSession) {
      await this.xrSession.end().catch(() => {});
      this.xrSession = null;
    }
    this.inXrMode = false;
    this.reticle.visible = false;

    const res = await this.cameraCtrl.startCamera();
    this._applyCameraResult(res);
  }

  async handleSwitchCamera() {
    if (this.inXrMode) return;
    const res = await this.cameraCtrl.switchCamera();
    this._applyCameraResult(res);
  }

  _applyCameraResult(res) {
    if (res.ok) {
      this.permissionCard.classList.add('hidden');
      const camKind = res.isMobile
        ? res.facingMode === 'user'
          ? 'Phone Front Camera'
          : 'Phone Rear Camera'
        : 'Laptop Webcam';
      this.setModeBadge(`${camKind} Active`, true);
      const labelSuffix = res.deviceLabel ? ` (${res.deviceLabel})` : '';
      this.surfaceHint.textContent = `${camKind}${labelSuffix} active. Tap screen to place molecules, drag to move, scroll/pinch to zoom.`;
      if (this.switchCamBtn) {
        this.switchCamBtn.classList.toggle('hidden', (res.deviceCount || 0) < 2);
      }
      if (this.placedObjects.length === 0) {
        this.placeMoleculeAtPosition(new THREE.Vector3(0, 0.05, 0));
      }
    } else {
      if (this.switchCamBtn) {
        this.switchCamBtn.classList.add('hidden');
      }
      this.permissionMsg.textContent = res.reason;
      this.permissionCard.classList.remove('hidden');
      this.setModeBadge('Camera Unavailable — 3D Overlay Mode', true);
    }
  }

  async startMarkerlessXr() {
    const xrStatus = await checkWebXRSupport();
    if (!xrStatus.supported) {
      this.surfaceHint.textContent = xrStatus.reason;
      return;
    }
    try {
      this.cameraCtrl.stopCamera();
      const overlayRoot = document.getElementById('ar-overlay');
      const session = await navigator.xr.requestSession('immersive-ar', {
        requiredFeatures: ['hit-test'],
        optionalFeatures: ['dom-overlay'],
        domOverlay: { root: overlayRoot }
      });
      this.xrSession = session;
      this.inXrMode = true;
      this.permissionCard.classList.add('hidden');

      session.addEventListener('end', () => {
        this.inXrMode = false;
        this.xrSession = null;
        this.xrHitTestSource = null;
        this.reticle.visible = false;
        this.setModeBadge('Camera Fallback Mode (Not Tracked Spatial AR)', true);
      });

      session.addEventListener('select', () => {
        if (this.reticle.visible) {
          const pos = new THREE.Vector3().setFromMatrixPosition(this.reticle.matrix);
          pos.y += 0.12;
          this.placeMoleculeAtPosition(pos, 0.14);
        }
      });

      await this.renderer.xr.setSession(session);
      this.xrReferenceSpace = await session.requestReferenceSpace('local');
      this.xrViewerSpace = await session.requestReferenceSpace('viewer');
      this.xrHitTestSource = await session.requestHitTestSource({ space: this.xrViewerSpace });

      this.setModeBadge('WebXR Markerless AR Active', false, true);
      this.surfaceHint.textContent = 'Point at a table or floor. Tap screen when the cyan ring appears to place.';
    } catch (err) {
      this.surfaceHint.textContent = 'Could not start WebXR session (' + err.message + '). Staying in Camera Fallback Mode.';
      await this.startCameraFallback();
    }
  }

  placeMoleculeAtReticleOrDefault() {
    if (this.inXrMode && this.reticle.visible) {
      const pos = new THREE.Vector3().setFromMatrixPosition(this.reticle.matrix);
      pos.y += 0.12;
      this.placeMoleculeAtPosition(pos, 0.14);
    } else {
      const spreadX = (this.placedObjects.length % 3 - 1) * 0.55;
      const spreadY = ((Math.floor(this.placedObjects.length / 3) % 2) - 0.5) * 0.25;
      this.placeMoleculeAtPosition(new THREE.Vector3(spreadX, spreadY, 0), this.inXrMode ? 0.14 : 0.34);
    }
  }

  placeMoleculeAtPosition(position, scale = this.inXrMode ? 0.14 : 0.34) {
    this.arReactionAnimator.clearMeshes();
    const molId = this.moleculeSelect.value || 'h2o';
    const group = buildMoleculeGroup(molId, scale);
    group.position.copy(position);
    this.scene.add(group);
    this.placedObjects.push(group);
    this.selectPlaced(group);
    this.updatePlacedCount();
  }

  selectPlaced(group) {
    this.selectedPlaced = group;
    const mol = getMoleculeById(group.userData.moleculeId);
    this.reactionStatusEl.textContent = `Selected: ${mol.name} (${mol.formula}) — use Scale / Rotate / Remove or run a reaction.`;
  }

  scaleSelected(factor) {
    if (!this.selectedPlaced) return;
    const next = Math.max(0.06, Math.min(1.4, this.selectedPlaced.scale.x * factor));
    this.selectedPlaced.scale.setScalar(next);
  }

  rotateSelected(deltaRad) {
    if (!this.selectedPlaced) return;
    this.selectedPlaced.rotation.y += deltaRad;
  }

  removeSelected() {
    if (!this.selectedPlaced) return;
    this.scene.remove(this.selectedPlaced);
    this.placedObjects = this.placedObjects.filter((g) => g !== this.selectedPlaced);
    this.selectedPlaced = this.placedObjects[this.placedObjects.length - 1] || null;
    this.updatePlacedCount();
  }

  clearAllPlaced() {
    for (const g of this.placedObjects) {
      this.scene.remove(g);
    }
    this.placedObjects = [];
    this.selectedPlaced = null;
    this.arReactionAnimator.clearMeshes();
    this.updatePlacedCount();
    this.reactionStatusEl.textContent = 'Workspace cleared. Tap to place molecules.';
  }

  updatePlacedCount() {
    this.placedCountEl.textContent = String(this.placedObjects.length);
  }

  triggerReactionInAr() {
    // Check if placed molecules already match a supported reaction; otherwise run the selected reaction in AR space
    const counts = {};
    for (const g of this.placedObjects) {
      const id = g.userData.moleculeId;
      counts[id] = (counts[id] || 0) + 1;
    }
    const matched = findMatchingReactionByQuantities(counts);
    const rxn = matched || getReactionById(this.reactionSelect.value);

    // Anchor reaction at centroid of placed molecules or reticle/origin
    const origin = new THREE.Vector3(0, 0, 0);
    if (this.placedObjects.length > 0) {
      for (const g of this.placedObjects) origin.add(g.position);
      origin.divideScalar(this.placedObjects.length);
    } else if (this.inXrMode && this.reticle.visible) {
      origin.setFromMatrixPosition(this.reticle.matrix);
      origin.y += 0.14;
    }

    for (const g of this.placedObjects) this.scene.remove(g);
    this.placedObjects = [];
    this.selectedPlaced = null;
    this.updatePlacedCount();

    this.arReactionGroup.position.copy(origin);
    this.arReactionAnimator.loadReaction(rxn, this.inXrMode ? 0.12 : 0.34);
    this.arReactionAnimator.restart();
    this.reactionStatusEl.textContent = `Running ${rxn.equation} in AR view…`;
  }

  setModeBadge(text, isFallback, isXrLive = false) {
    this.modeBadge.textContent = text;
    this.modeBadge.classList.toggle('fallback', !!isFallback);
    this.modeBadge.classList.toggle('xr-live', !!isXrLive);
  }

  resize() {
    const w = this.container.clientWidth || window.innerWidth;
    const h = this.container.clientHeight || window.innerHeight;
    this.camera.aspect = w / h;
    this.camera.updateProjectionMatrix();
    this.renderer.setSize(w, h);
  }

  startRenderLoop() {
    this.renderer.setAnimationLoop((timestamp, xrFrame) => {
      if (!this.active) return;
      const dt = Math.min(0.05, this.clock.getDelta());

      if (this.inXrMode && xrFrame && this.xrHitTestSource && this.xrReferenceSpace) {
        const hits = xrFrame.getHitTestResults(this.xrHitTestSource);
        if (hits.length > 0) {
          const pose = hits[0].getPose(this.xrReferenceSpace);
          if (pose) {
            this.reticle.visible = true;
            this.reticle.matrix.fromArray(pose.transform.matrix);
          }
        } else {
          this.reticle.visible = false;
        }
      }

      for (const g of this.placedObjects) {
        g.rotation.y += dt * 0.25;
      }

      this.arReactionAnimator.update(dt);
      this.renderer.render(this.scene, this.camera);
    });
  }
}
