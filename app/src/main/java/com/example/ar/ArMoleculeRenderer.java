package com.example.ar;

import android.opengl.GLES20;
import android.opengl.GLSurfaceView;
import android.opengl.Matrix;
import com.example.model.AtomNode;
import com.example.model.BondEdge;
import com.example.model.ChemicalReaction;
import com.example.model.ChemicalReaction.MoleculePlacement;
import com.example.model.Molecule;
import com.example.model.MoleculeCatalog;
import com.example.model.ReactionCatalog;
import com.google.ar.core.Anchor;
import com.google.ar.core.Config;
import com.google.ar.core.Frame;
import com.google.ar.core.HitResult;
import com.google.ar.core.InstantPlacementPoint;
import com.google.ar.core.Plane;
import com.google.ar.core.Pose;
import com.google.ar.core.Session;
import com.google.ar.core.Trackable;
import com.google.ar.core.TrackingState;
import java.util.List;
import javax.microedition.khronos.egl.EGLConfig;
import javax.microedition.khronos.opengles.GL10;

/**
 * Lightweight OpenGL ES 2.0 renderer integrating Google ARCore (horizontal plane + Instant Placement)
 * with an interactive 3D Lab fallback mode when ARCore is unavailable.
 */
public final class ArMoleculeRenderer implements GLSurfaceView.Renderer {

    public enum SurfaceStatus {
        SCANNING,
        PLANE_READY,
        INSTANT_READY,
        PLACED,
        LAB_3D_MODE
    }

    public enum AppMode {
        MOLECULES,
        REACTIONS
    }

    public enum ReactionPhase {
        REACTANTS,
        COMBINING,
        PRODUCTS
    }

    public interface StatusListener {
        void onSurfaceStatusChanged(SurfaceStatus status);
        void onReactionPhaseChanged(ReactionPhase phase, boolean isAnimating);
    }

    private static final float[] COLOR_PLANE_RETICLE = new float[]{0.16f, 0.85f, 0.62f, 0.88f};
    private static final float[] COLOR_INSTANT_RETICLE = new float[]{0.22f, 0.74f, 0.97f, 0.80f};
    private static final float[] COLOR_PLACED_BASE = new float[]{0.22f, 0.74f, 0.97f, 0.35f};

    private final DisplayRotationHelper displayRotationHelper;
    private final StatusListener statusListener;
    private final BackgroundRenderer backgroundRenderer = new BackgroundRenderer();
    private final MoleculeGeometryRenderer geometryRenderer = new MoleculeGeometryRenderer();
    private final SurfaceIndicatorRenderer surfaceIndicatorRenderer = new SurfaceIndicatorRenderer();

    private volatile Session session;
    private volatile boolean lab3dMode = false;
    private volatile boolean cameraTextureBound = false;

    private volatile AppMode appMode = AppMode.MOLECULES;
    private volatile Molecule currentMolecule = MoleculeCatalog.getById("h2o");
    private volatile ChemicalReaction currentReaction = ReactionCatalog.getById("water_formation");

    private volatile float userYawDeg = 18f;
    private volatile float userPitchDeg = 12f;
    private volatile float userScale = 1.0f;
    private volatile boolean autoRotate = true;

    private volatile boolean pendingTap = false;
    private volatile float tapX;
    private volatile float tapY;
    private volatile boolean pendingClearAnchor = false;

    private volatile boolean reactionPlaying = false;
    private volatile float reactionProgress = 0f; // 0 = reactants, 1 = products
    private ReactionPhase lastReportedPhase = ReactionPhase.REACTANTS;

    private Anchor anchor;
    private boolean planeFindingPaused = false;
    private SurfaceStatus lastReportedStatus = null;

    private int viewportWidth = 1;
    private int viewportHeight = 1;
    private long lastFrameTimeNs = 0L;

    private final float[] viewMatrix = new float[16];
    private final float[] projMatrix = new float[16];
    private final float[] anchorMatrix = new float[16];
    private final float[] reticleMatrix = new float[16];
    private final float[] rootModelMatrix = new float[16];
    private final float[] subModelMatrix = new float[16];

    public ArMoleculeRenderer(DisplayRotationHelper displayRotationHelper, StatusListener statusListener) {
        this.displayRotationHelper = displayRotationHelper;
        this.statusListener = statusListener;
    }

    public void setSession(Session session) {
        this.session = session;
        this.cameraTextureBound = false;
        this.planeFindingPaused = false;
    }

    public void setLab3dMode(boolean enabled) {
        this.lab3dMode = enabled;
        if (enabled) {
            reportStatus(SurfaceStatus.LAB_3D_MODE);
        } else if (anchor != null) {
            reportStatus(SurfaceStatus.PLACED);
        } else {
            reportStatus(SurfaceStatus.SCANNING);
        }
    }

    public boolean isLab3dMode() {
        return lab3dMode;
    }

    public boolean hasPlacedAnchor() {
        return anchor != null || lab3dMode;
    }

    public void setAppMode(AppMode mode) {
        this.appMode = mode;
        resetReaction();
    }

    public void setSelectedMolecule(Molecule molecule) {
        this.currentMolecule = molecule;
    }

    public void setSelectedReaction(ChemicalReaction reaction) {
        this.currentReaction = reaction;
        resetReaction();
    }

    public void triggerReaction() {
        reactionProgress = 0f;
        reactionPlaying = true;
        reportReactionPhase(ReactionPhase.REACTANTS, true);
    }

    public void resetReaction() {
        reactionPlaying = false;
        reactionProgress = 0f;
        reportReactionPhase(ReactionPhase.REACTANTS, false);
    }

    public void rotateBy(float deltaYawDeg, float deltaPitchDeg) {
        userYawDeg += deltaYawDeg;
        userPitchDeg = Math.max(-75f, Math.min(75f, userPitchDeg + deltaPitchDeg));
    }

    public void scaleBy(float scaleFactor) {
        userScale = Math.max(0.45f, Math.min(2.6f, userScale * scaleFactor));
    }

    public void setAutoRotate(boolean autoRotate) {
        this.autoRotate = autoRotate;
    }

    public void onTap(float x, float y) {
        if (lab3dMode) {
            return;
        }
        tapX = x;
        tapY = y;
        pendingTap = true;
    }

    public void clearPlacement() {
        pendingClearAnchor = true;
    }

    @Override
    public void onSurfaceCreated(GL10 gl, EGLConfig config) {
        GLES20.glClearColor(0.05f, 0.08f, 0.14f, 1.0f);
        GLES20.glEnable(GLES20.GL_DEPTH_TEST);
        backgroundRenderer.createOnGlThread();
        geometryRenderer.createOnGlThread();
        surfaceIndicatorRenderer.createOnGlThread();
        cameraTextureBound = false;
        lastFrameTimeNs = System.nanoTime();
    }

    @Override
    public void onSurfaceChanged(GL10 gl, int width, int height) {
        viewportWidth = Math.max(1, width);
        viewportHeight = Math.max(1, height);
        GLES20.glViewport(0, 0, viewportWidth, viewportHeight);
        displayRotationHelper.onSurfaceChanged(viewportWidth, viewportHeight);
    }

    @Override
    public void onDrawFrame(GL10 gl) {
        GLES20.glClear(GLES20.GL_COLOR_BUFFER_BIT | GLES20.GL_DEPTH_BUFFER_BIT);

        long nowNs = System.nanoTime();
        float dt = Math.min(0.1f, Math.max(0.001f, (nowNs - lastFrameTimeNs) / 1_000_000_000.0f));
        lastFrameTimeNs = nowNs;

        if (autoRotate) {
            userYawDeg = (userYawDeg + 22.0f * dt) % 360.0f;
        }

        if (reactionPlaying) {
            reactionProgress += dt / 3.2f;
            if (reactionProgress >= 1.0f) {
                reactionProgress = 1.0f;
                reactionPlaying = false;
                reportReactionPhase(ReactionPhase.PRODUCTS, false);
            } else if (reactionProgress < 0.38f) {
                reportReactionPhase(ReactionPhase.REACTANTS, true);
            } else if (reactionProgress < 0.58f) {
                reportReactionPhase(ReactionPhase.COMBINING, true);
            } else {
                reportReactionPhase(ReactionPhase.PRODUCTS, true);
            }
        }

        Session activeSession = this.session;
        if (lab3dMode || activeSession == null) {
            drawLab3dFrame();
            return;
        }

        try {
            if (!cameraTextureBound) {
                activeSession.setCameraTextureName(backgroundRenderer.getTextureId());
                cameraTextureBound = true;
            }
            displayRotationHelper.updateSessionIfNeeded(activeSession);

            Frame frame = activeSession.update();
            backgroundRenderer.drawArCamera(frame);

            if (pendingClearAnchor) {
                pendingClearAnchor = false;
                detachAnchorAndResumeScanning(activeSession);
            }

            if (frame.getCamera().getTrackingState() != TrackingState.TRACKING) {
                if (anchor == null) {
                    reportStatus(SurfaceStatus.SCANNING);
                }
                return;
            }

            frame.getCamera().getViewMatrix(viewMatrix, 0);
            frame.getCamera().getProjectionMatrix(projMatrix, 0, 0.05f, 20.0f);
            float lightIntensity = Math.max(0.6f, Math.min(1.4f, frame.getLightEstimate().getPixelIntensity() * 1.4f));

            if (pendingTap) {
                pendingTap = false;
                handlePlacementTap(activeSession, frame, tapX, tapY);
            }

            if (anchor == null) {
                drawCenterSurfaceReticle(frame);
            } else if (anchor.getTrackingState() == TrackingState.TRACKING) {
                anchor.getPose().toMatrix(anchorMatrix, 0);
                surfaceIndicatorRenderer.drawRing(viewMatrix, projMatrix, anchorMatrix, 0.14f * userScale, COLOR_PLACED_BASE, false);
                drawContentAtAnchor(anchorMatrix, lightIntensity);
                reportStatus(SurfaceStatus.PLACED);
            }
        } catch (Throwable ignored) {
            // Keep rendering resilient if session pauses mid-frame
        }
    }

    private void drawLab3dFrame() {
        backgroundRenderer.drawLabBackground();
        reportStatus(SurfaceStatus.LAB_3D_MODE);

        float aspect = (float) viewportWidth / (float) viewportHeight;
        Matrix.perspectiveM(projMatrix, 0, 44f, aspect, 0.05f, 20f);
        Matrix.setLookAtM(viewMatrix, 0, 0f, 0.34f, 0.80f, 0f, 0.12f, 0f, 0f, 1f, 0f);
        Matrix.setIdentityM(anchorMatrix, 0);

        surfaceIndicatorRenderer.drawRing(viewMatrix, projMatrix, anchorMatrix, 0.18f * userScale, COLOR_PLACED_BASE, false);
        drawContentAtAnchor(anchorMatrix, 1.05f);
    }

    private void drawCenterSurfaceReticle(Frame frame) {
        float cx = viewportWidth * 0.5f;
        float cy = viewportHeight * 0.5f;

        HitResult planeHit = findHorizontalPlaneHit(frame, cx, cy);
        if (planeHit != null) {
            planeHit.getHitPose().toMatrix(reticleMatrix, 0);
            surfaceIndicatorRenderer.drawRing(viewMatrix, projMatrix, reticleMatrix, 0.11f, COLOR_PLANE_RETICLE, true);
            reportStatus(SurfaceStatus.PLANE_READY);
            return;
        }

        HitResult instantHit = findInstantPlacementHit(frame, cx, cy);
        if (instantHit != null) {
            instantHit.getHitPose().toMatrix(reticleMatrix, 0);
            surfaceIndicatorRenderer.drawRing(viewMatrix, projMatrix, reticleMatrix, 0.11f, COLOR_INSTANT_RETICLE, true);
            reportStatus(SurfaceStatus.INSTANT_READY);
            return;
        }

        reportStatus(SurfaceStatus.SCANNING);
    }

    private void handlePlacementTap(Session activeSession, Frame frame, float x, float y) {
        HitResult hit = findHorizontalPlaneHit(frame, x, y);
        if (hit == null) {
            hit = findInstantPlacementHit(frame, x, y);
        }
        if (hit != null) {
            if (anchor != null) {
                anchor.detach();
            }
            anchor = hit.createAnchor();
            pauseUnnecessarySurfaceDetection(activeSession);
            reportStatus(SurfaceStatus.PLACED);
        }
    }

    private HitResult findHorizontalPlaneHit(Frame frame, float x, float y) {
        List<HitResult> hits = frame.hitTest(x, y);
        for (HitResult hit : hits) {
            Trackable trackable = hit.getTrackable();
            if (trackable instanceof Plane) {
                Plane plane = (Plane) trackable;
                if (plane.getType() == Plane.Type.HORIZONTAL_UPWARD_FACING
                        && plane.getTrackingState() == TrackingState.TRACKING
                        && plane.isPoseInPolygon(hit.getHitPose())) {
                    return hit;
                }
            }
        }
        return null;
    }

    private HitResult findInstantPlacementHit(Frame frame, float x, float y) {
        List<HitResult> hits = frame.hitTestInstantPlacement(x, y, 1.2f);
        for (HitResult hit : hits) {
            Trackable trackable = hit.getTrackable();
            if (trackable instanceof InstantPlacementPoint
                    && trackable.getTrackingState() == TrackingState.TRACKING) {
                return hit;
            }
        }
        return null;
    }

    private void pauseUnnecessarySurfaceDetection(Session activeSession) {
        if (!planeFindingPaused) {
            Config config = activeSession.getConfig();
            config.setPlaneFindingMode(Config.PlaneFindingMode.DISABLED);
            activeSession.configure(config);
            planeFindingPaused = true;
        }
    }

    private void detachAnchorAndResumeScanning(Session activeSession) {
        if (anchor != null) {
            anchor.detach();
            anchor = null;
        }
        if (planeFindingPaused) {
            Config config = activeSession.getConfig();
            config.setPlaneFindingMode(Config.PlaneFindingMode.HORIZONTAL);
            config.setInstantPlacementMode(Config.InstantPlacementMode.LOCAL_Y_UP);
            activeSession.configure(config);
            planeFindingPaused = false;
        }
        reportStatus(SurfaceStatus.SCANNING);
    }

    private void drawContentAtAnchor(float[] baseAnchorMatrix, float lightIntensity) {
        Matrix.setIdentityM(rootModelMatrix, 0);
        // Hover slightly above surface so bottom atoms never clip into the table
        Matrix.translateM(rootModelMatrix, 0, 0f, 0.16f * userScale, 0f);
        Matrix.rotateM(rootModelMatrix, 0, userYawDeg, 0f, 1f, 0f);
        Matrix.rotateM(rootModelMatrix, 0, userPitchDeg, 1f, 0f, 0f);
        Matrix.scaleM(rootModelMatrix, 0, userScale, userScale, userScale);

        Matrix.multiplyMM(subModelMatrix, 0, baseAnchorMatrix, 0, rootModelMatrix, 0);

        geometryRenderer.beginBatch();
        if (appMode == AppMode.MOLECULES) {
            drawSingleMolecule(currentMolecule, subModelMatrix, 1.0f, lightIntensity);
        } else {
            drawReactionScene(currentReaction, subModelMatrix, lightIntensity);
        }
        geometryRenderer.endBatch();
    }

    private void drawSingleMolecule(Molecule molecule, float[] modelMatrix, float scale, float lightIntensity) {
        float[] scaledMatrix = modelMatrix;
        if (Math.abs(scale - 1.0f) > 0.001f) {
            scaledMatrix = new float[16];
            float[] s = new float[16];
            Matrix.setIdentityM(s, 0);
            Matrix.scaleM(s, 0, scale, scale, scale);
            Matrix.multiplyMM(scaledMatrix, 0, modelMatrix, 0, s, 0);
        }

        for (BondEdge bond : molecule.bonds) {
            AtomNode a = molecule.atoms.get(bond.atomA);
            AtomNode b = molecule.atoms.get(bond.atomB);
            geometryRenderer.drawBond(
                    viewMatrix,
                    projMatrix,
                    scaledMatrix,
                    a.x, a.y, a.z,
                    b.x, b.y, b.z,
                    bond.bondOrder,
                    lightIntensity);
        }

        for (AtomNode atom : molecule.atoms) {
            geometryRenderer.drawAtom(
                    viewMatrix,
                    projMatrix,
                    scaledMatrix,
                    atom.x, atom.y, atom.z,
                    atom.element.renderRadiusMeters,
                    atom.element.rgba,
                    lightIntensity);
        }
    }

    private void drawReactionScene(ChemicalReaction reaction, float[] originMatrix, float lightIntensity) {
        float p = reactionProgress;
        float[] offsetMatrix = new float[16];
        float[] instanceMatrix = new float[16];

        if (p < 0.50f) {
            // Phase 1: Reactants approach center (0.0 -> 0.40) and shrink into transition state (0.35 -> 0.50)
            float convergeT = Math.min(1f, p / 0.40f);
            float smoothConverge = convergeT * convergeT * (3f - 2f * convergeT);
            float spread = 1.0f - smoothConverge * 0.85f;
            float molScale = p < 0.36f ? 0.85f : 0.85f * (1.0f - (p - 0.36f) / 0.14f * 0.72f);

            for (MoleculePlacement mp : reaction.reactants) {
                Molecule mol = MoleculeCatalog.getById(mp.moleculeId);
                Matrix.setIdentityM(offsetMatrix, 0);
                Matrix.translateM(offsetMatrix, 0, mp.offsetX * spread, mp.offsetY * spread, mp.offsetZ * spread);
                Matrix.multiplyMM(instanceMatrix, 0, originMatrix, 0, offsetMatrix, 0);
                drawSingleMolecule(mol, instanceMatrix, Math.max(0.18f, molScale), lightIntensity);
            }
        } else {
            // Phase 2: Products emerge from center (0.50 -> 1.00)
            float emergeT = (p - 0.50f) / 0.50f;
            float smoothEmerge = emergeT * emergeT * (3f - 2f * emergeT);
            float spread = 0.15f + smoothEmerge * 0.85f;
            float molScale = 0.24f + smoothEmerge * 0.61f;

            for (MoleculePlacement mp : reaction.products) {
                Molecule mol = MoleculeCatalog.getById(mp.moleculeId);
                Matrix.setIdentityM(offsetMatrix, 0);
                Matrix.translateM(offsetMatrix, 0, mp.offsetX * spread, mp.offsetY * spread, mp.offsetZ * spread);
                Matrix.multiplyMM(instanceMatrix, 0, originMatrix, 0, offsetMatrix, 0);
                drawSingleMolecule(mol, instanceMatrix, molScale, lightIntensity);
            }
        }

        // Reaction energy glow sphere during bond rearrangement (0.34 -> 0.64)
        if (p > 0.34f && p < 0.64f) {
            float glowFactor = 1.0f - Math.abs(p - 0.49f) / 0.15f;
            float glowRadius = 0.04f + 0.11f * Math.max(0f, glowFactor);
            geometryRenderer.drawEnergyGlow(viewMatrix, projMatrix, originMatrix, glowRadius);
        }
    }

    private void reportStatus(SurfaceStatus status) {
        if (status != lastReportedStatus) {
            lastReportedStatus = status;
            if (statusListener != null) {
                statusListener.onSurfaceStatusChanged(status);
            }
        }
    }

    private void reportReactionPhase(ReactionPhase phase, boolean isAnimating) {
        if (phase != lastReportedPhase || !isAnimating) {
            lastReportedPhase = phase;
            if (statusListener != null) {
                statusListener.onReactionPhaseChanged(phase, isAnimating);
            }
        }
    }
}
