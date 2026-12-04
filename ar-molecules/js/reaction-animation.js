import * as THREE from 'three';
import { buildMoleculeGroup } from './molecules.js';

export const ANIMATION_STAGES = [
  'Stage 1: Reactants Appear',
  'Stage 2: Reactants Move Closer',
  'Stage 3: Existing Bonds Highlighted',
  'Stage 4: Reactant Bonds Break',
  'Stage 5: Atoms Rearrange',
  'Stage 6: New Bonds Form',
  'Stage 7: Products Appear',
  'Stage 8: Balanced Equation Complete'
];

export function getStageIndex(progress) {
  if (progress < 0.12) return 0;
  if (progress < 0.28) return 1;
  if (progress < 0.40) return 2;
  if (progress < 0.52) return 3;
  if (progress < 0.66) return 4;
  if (progress < 0.80) return 5;
  if (progress < 0.92) return 6;
  return 7;
}

function layoutPositions(totalCount, sideSign, spreadX = 2.1, stepY = 1.15) {
  const positions = [];
  const cols = totalCount > 4 ? 2 : 1;
  const rows = Math.ceil(totalCount / cols);
  for (let i = 0; i < totalCount; i++) {
    const col = i % cols;
    const row = Math.floor(i / cols);
    const x = sideSign * (spreadX + col * 1.35);
    const y = ((rows - 1) * 0.5 - row) * stepY;
    const z = ((i % 3) - 1) * 0.45;
    positions.push(new THREE.Vector3(x, y, z));
  }
  return positions;
}

function setGroupOpacity(group, opacity, bondOpacity = opacity, bondEmissiveHex = 0x000000, bondEmissiveIntensity = 0) {
  for (const atomMesh of group.userData.atomMeshes || []) {
    atomMesh.material.opacity = opacity;
  }
  for (const bondGroup of group.userData.bondGroups || []) {
    bondGroup.traverse((child) => {
      if (child.isMesh && child.material) {
        child.material.opacity = bondOpacity;
        child.material.emissive.setHex(bondEmissiveHex);
        child.material.emissiveIntensity = bondEmissiveIntensity;
      }
    });
  }
}

export class ReactionAnimator {
  constructor(parentGroup, onProgressCallback) {
    this.parentGroup = parentGroup;
    this.onProgressCallback = onProgressCallback;
    this.root = new THREE.Group();
    this.parentGroup.add(this.root);

    this.reaction = null;
    this.reactantGroups = [];
    this.productGroups = [];
    this.reactantStarts = [];
    this.productTargets = [];

    this.energyOrb = new THREE.Mesh(
      new THREE.SphereGeometry(0.65, 24, 18),
      new THREE.MeshBasicMaterial({
        color: 0x22d3ee,
        transparent: true,
        opacity: 0
      })
    );
    this.sunlightGroup = new THREE.Group();
    this.progress = 0;
    this.playing = false;
    this.speed = 1;
    this.durationSec = 8.0;
  }

  loadReaction(reaction, baseScale = 1) {
    this.reaction = reaction;
    this.clearMeshes();

    const rFlat = [];
    for (const item of reaction.reactants) {
      for (let i = 0; i < item.count; i++) rFlat.push(item.id);
    }
    const pFlat = [];
    for (const item of reaction.products) {
      for (let i = 0; i < item.count; i++) pFlat.push(item.id);
    }

    const rScale = rFlat.length > 6 ? 0.52 * baseScale : 0.78 * baseScale;
    const pScale = pFlat.length > 4 ? 0.55 * baseScale : 0.80 * baseScale;

    this.reactantStarts = layoutPositions(rFlat.length, -1, 1.9 * baseScale, 1.05 * baseScale);
    this.productTargets = layoutPositions(pFlat.length, 1, 1.9 * baseScale, 1.15 * baseScale);

    rFlat.forEach((molId, i) => {
      const g = buildMoleculeGroup(molId, rScale);
      g.userData.baseScale = rScale;
      g.position.copy(this.reactantStarts[i]);
      this.root.add(g);
      this.reactantGroups.push(g);
    });

    pFlat.forEach((molId, i) => {
      const g = buildMoleculeGroup(molId, pScale);
      g.userData.baseScale = pScale;
      g.position.set(0, 0, 0);
      g.visible = false;
      this.root.add(g);
      this.productGroups.push(g);
    });

    this.energyOrb.scale.setScalar(baseScale);
    this.root.add(this.energyOrb);

    // Optional sunlight photon particles for Photosynthesis
    if (reaction.isPhotosynthesis) {
      for (let i = 0; i < 6; i++) {
        const photon = new THREE.Mesh(
          new THREE.SphereGeometry(0.11 * baseScale, 12, 10),
          new THREE.MeshBasicMaterial({ color: 0xfacc15, transparent: true, opacity: 0 })
        );
        photon.userData.offset = i;
        this.sunlightGroup.add(photon);
      }
      this.root.add(this.sunlightGroup);
    }

    this.seek(0);
  }

  clearMeshes() {
    while (this.root.children.length > 0) {
      this.root.remove(this.root.children[0]);
    }
    while (this.sunlightGroup.children.length > 0) {
      this.sunlightGroup.remove(this.sunlightGroup.children[0]);
    }
    this.reactantGroups = [];
    this.productGroups = [];
  }

  play() {
    if (this.progress >= 1) this.progress = 0;
    this.playing = true;
  }

  pause() {
    this.playing = false;
  }

  resume() {
    if (this.progress < 1) this.playing = true;
  }

  restart() {
    this.progress = 0;
    this.playing = true;
    this.seek(0);
  }

  setSpeed(speed) {
    this.speed = speed;
  }

  seek(t) {
    this.progress = Math.max(0, Math.min(1, t));
    this.applyFrame(this.progress);
    if (this.onProgressCallback) {
      this.onProgressCallback(this.progress, getStageIndex(this.progress), this.playing);
    }
  }

  update(dtSec) {
    if (!this.playing) return;
    const next = this.progress + (dtSec * this.speed) / this.durationSec;
    if (next >= 1) {
      this.playing = false;
      this.seek(1);
    } else {
      this.seek(next);
    }
  }

  applyFrame(p) {
    // Stage 1 (0..0.12): Reactants appear
    // Stage 2 (0.12..0.28): Move closer
    // Stage 3 (0.28..0.40): Existing bonds highlighted
    // Stage 4 (0.40..0.52): Reactant bonds break
    // Stage 5 (0.52..0.66): Atoms rearrange (energy orb active)
    // Stage 6 (0.66..0.80): New bonds form
    // Stage 7 (0.80..0.92): Products appear at target positions
    // Stage 8 (0.92..1.00): Complete
    const convergeT = p < 0.12 ? 0 : Math.min(1, (p - 0.12) / 0.24);
    const smoothConverge = convergeT * convergeT * (3 - 2 * convergeT);

    // Reactants visible until p = 0.56
    const showReactants = p < 0.58;
    this.reactantGroups.forEach((g, idx) => {
      g.visible = showReactants;
      if (!showReactants) return;

      const start = this.reactantStarts[idx];
      g.position.lerpVectors(start, new THREE.Vector3(0, 0, 0), smoothConverge * 0.92);

      const appearScale = p < 0.12 ? 0.3 + 0.7 * (p / 0.12) : 1;
      const shrinkT = p > 0.48 ? 1 - ((p - 0.48) / 0.10) * 0.65 : 1;
      g.scale.setScalar(g.userData.baseScale * appearScale * Math.max(0.25, shrinkT));
      g.rotation.y = p * Math.PI * 1.4;

      if (p >= 0.28 && p < 0.40) {
        // Stage 3: highlight bonds
        const pulse = 0.5 + 0.5 * Math.sin((p - 0.28) * 60);
        setGroupOpacity(g, 1, 1, 0x22d3ee, 0.35 + pulse * 0.55);
      } else if (p >= 0.40) {
        // Stage 4: reactant bonds break & fade
        const breakFade = Math.max(0, 1 - (p - 0.40) / 0.12);
        const atomFade = p > 0.50 ? Math.max(0.2, 1 - (p - 0.50) / 0.08) : 1;
        setGroupOpacity(g, atomFade, breakFade, 0xf59e0b, 0.6);
      } else {
        setGroupOpacity(g, 1, 1, 0x000000, 0);
      }
    });

    // Energy rearrangement orb (Stages 4-6: 0.42..0.72)
    if (p >= 0.42 && p <= 0.72) {
      const mid = 1 - Math.abs(p - 0.57) / 0.15;
      this.energyOrb.visible = true;
      this.energyOrb.material.opacity = Math.max(0, mid * 0.58);
      this.energyOrb.material.color.setHex(this.reaction?.isPhotosynthesis ? 0xfacc15 : 0x22d3ee);
      this.energyOrb.scale.setScalar(0.5 + mid * 1.1);
    } else {
      this.energyOrb.visible = false;
    }

    // Sunlight photons for photosynthesis
    this.sunlightGroup.children.forEach((photon) => {
      if (p < 0.55) {
        photon.visible = true;
        const k = photon.userData.offset;
        const fall = ((p * 2.2 + k * 0.15) % 1);
        photon.position.set(-1.2 + k * 0.48, 2.2 - fall * 2.4, (k % 2 === 0 ? 0.3 : -0.3));
        photon.material.opacity = 0.85;
      } else {
        photon.visible = false;
      }
    });

    // Products emerge (Stages 6-8: 0.56..1.0)
    const showProducts = p >= 0.54;
    const expandT = p <= 0.54 ? 0 : Math.min(1, (p - 0.54) / 0.34);
    const smoothExpand = expandT * expandT * (3 - 2 * expandT);

    this.productGroups.forEach((g, idx) => {
      g.visible = showProducts;
      if (!showProducts) return;

      const target = this.productTargets[idx];
      g.position.lerpVectors(new THREE.Vector3(0, 0, 0), target, smoothExpand);
      const growScale = 0.28 + 0.72 * smoothExpand;
      g.scale.setScalar(g.userData.baseScale * growScale);
      g.rotation.y = (1 - smoothExpand) * Math.PI + p * 0.4;

      const bondGrow = p < 0.66 ? 0.15 : Math.min(1, (p - 0.66) / 0.14);
      const glow = p >= 0.66 && p < 0.82 ? 0.45 : 0;
      setGroupOpacity(g, Math.min(1, 0.35 + smoothExpand * 0.65), bondGrow, 0xa855f7, glow);
    });
  }
}
