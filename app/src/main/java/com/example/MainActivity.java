package com.example;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.content.res.ColorStateList;
import android.graphics.drawable.GradientDrawable;
import android.opengl.GLSurfaceView;
import android.os.Bundle;
import android.view.GestureDetector;
import android.view.MotionEvent;
import android.view.ScaleGestureDetector;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.example.ar.ArMoleculeRenderer;
import com.example.ar.ArMoleculeRenderer.AppMode;
import com.example.ar.ArMoleculeRenderer.ReactionPhase;
import com.example.ar.ArMoleculeRenderer.SurfaceStatus;
import com.example.ar.DisplayRotationHelper;
import com.example.model.ChemicalReaction;
import com.example.model.Element;
import com.example.model.Molecule;
import com.example.model.MoleculeCatalog;
import com.example.model.ReactionCatalog;
import com.example.ui.CatalogAdapter;
import com.google.android.material.button.MaterialButton;
import com.google.ar.core.ArCoreApk;
import com.google.ar.core.Config;
import com.google.ar.core.Session;
import com.google.ar.core.exceptions.CameraNotAvailableException;
import com.google.ar.core.exceptions.UnavailableException;
import java.util.List;

/**
 * Main activity hosting the ARCore/OpenGL ES molecule viewport and Material 3 XML HUD.
 */
public class MainActivity extends AppCompatActivity implements ArMoleculeRenderer.StatusListener {

    private GLSurfaceView glSurfaceView;
    private DisplayRotationHelper displayRotationHelper;
    private ArMoleculeRenderer renderer;

    private Session arSession;
    private boolean arInstallRequested = false;
    private boolean userForced3dMode = false;
    private boolean hasRequestedCameraOnce = false;
    private boolean autoRotateEnabled = true;
    private boolean infoCardVisible = true;

    private AppMode currentMode = AppMode.MOLECULES;
    private Molecule selectedMolecule;
    private ChemicalReaction selectedReaction;

    private View statusDot;
    private TextView tvArStatus;
    private TextView tvTapPrompt;
    private View permissionBanner;
    private View infoCard;
    private TextView tvInfoTitle;
    private TextView tvInfoBadge;
    private TextView tvInfoMeta;
    private TextView tvInfoDescription;
    private LinearLayout elementLegendRow;
    private LinearLayout reactionControlsRow;
    private MaterialButton btnRunReaction;
    private MaterialButton btnModeMolecules;
    private MaterialButton btnModeReactions;
    private ImageButton btnToggleAr3d;
    private ImageButton btnAutoRotate;
    private ImageButton btnReposition;
    private ImageButton btnToggleInfo;
    private RecyclerView catalogRecyclerView;
    private CatalogAdapter catalogAdapter;

    private final ActivityResultLauncher<String> cameraPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    permissionBanner.setVisibility(View.GONE);
                    userForced3dMode = false;
                    initializeArSessionIfPossible();
                } else {
                    permissionBanner.setVisibility(View.VISIBLE);
                    enable3dLabFallback();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        EdgeToEdge.enable(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        List<Molecule> molecules = MoleculeCatalog.getAll();
        List<ChemicalReaction> reactions = ReactionCatalog.getAll();
        selectedMolecule = molecules.get(0);
        selectedReaction = reactions.get(0);

        bindViews();
        applyEdgeToEdgeInsets();
        setupGlSurfaceAndGestures();
        setupCatalogAndButtons(molecules, reactions);
        refreshInfoCard();
        updateModeButtons();
    }

    private void bindViews() {
        glSurfaceView = findViewById(R.id.gl_surface_view);
        statusDot = findViewById(R.id.status_dot);
        tvArStatus = findViewById(R.id.tv_ar_status);
        tvTapPrompt = findViewById(R.id.tv_tap_prompt);
        permissionBanner = findViewById(R.id.permission_banner);
        infoCard = findViewById(R.id.info_card);
        tvInfoTitle = findViewById(R.id.tv_info_title);
        tvInfoBadge = findViewById(R.id.tv_info_badge);
        tvInfoMeta = findViewById(R.id.tv_info_meta);
        tvInfoDescription = findViewById(R.id.tv_info_description);
        elementLegendRow = findViewById(R.id.element_legend_row);
        reactionControlsRow = findViewById(R.id.reaction_controls_row);
        btnRunReaction = findViewById(R.id.btn_run_reaction);
        btnModeMolecules = findViewById(R.id.btn_mode_molecules);
        btnModeReactions = findViewById(R.id.btn_mode_reactions);
        btnToggleAr3d = findViewById(R.id.btn_toggle_ar_3d);
        btnAutoRotate = findViewById(R.id.btn_auto_rotate);
        btnReposition = findViewById(R.id.btn_reposition);
        btnToggleInfo = findViewById(R.id.btn_toggle_info);
        catalogRecyclerView = findViewById(R.id.catalog_recycler_view);
    }

    private void applyEdgeToEdgeInsets() {
        View root = findViewById(R.id.root_container);
        View topHud = findViewById(R.id.top_hud_container);
        View bottomDock = findViewById(R.id.bottom_dock);
        int baseTopPad = topHud.getPaddingTop();
        int baseBottomMargin = ((androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) bottomDock.getLayoutParams()).bottomMargin;

        ViewCompat.setOnApplyWindowInsetsListener(root, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            topHud.setPadding(topHud.getPaddingLeft(), baseTopPad + bars.top, topHud.getPaddingRight(), topHud.getPaddingBottom());
            androidx.constraintlayout.widget.ConstraintLayout.LayoutParams lp =
                    (androidx.constraintlayout.widget.ConstraintLayout.LayoutParams) bottomDock.getLayoutParams();
            lp.bottomMargin = baseBottomMargin + bars.bottom;
            bottomDock.setLayoutParams(lp);
            return windowInsets;
        });
    }

    @SuppressLint("ClickableViewAccessibility")
    private void setupGlSurfaceAndGestures() {
        displayRotationHelper = new DisplayRotationHelper(this);
        renderer = new ArMoleculeRenderer(displayRotationHelper, this);
        renderer.setSelectedMolecule(selectedMolecule);
        renderer.setSelectedReaction(selectedReaction);

        glSurfaceView.setPreserveEGLContextOnPause(true);
        glSurfaceView.setEGLContextClientVersion(2);
        glSurfaceView.setEGLConfigChooser(8, 8, 8, 8, 16, 0);
        glSurfaceView.setRenderer(renderer);
        glSurfaceView.setRenderMode(GLSurfaceView.RENDERMODE_CONTINUOUSLY);

        GestureDetector gestureDetector = new GestureDetector(this, new GestureDetector.SimpleOnGestureListener() {
            @Override
            public boolean onSingleTapUp(@NonNull MotionEvent e) {
                final float x = e.getX();
                final float y = e.getY();
                glSurfaceView.queueEvent(() -> renderer.onTap(x, y));
                return true;
            }

            @Override
            public boolean onScroll(MotionEvent e1, @NonNull MotionEvent e2, float distanceX, float distanceY) {
                if (renderer.hasPlacedAnchor()) {
                    final float dYaw = -distanceX * 0.35f;
                    final float dPitch = -distanceY * 0.25f;
                    glSurfaceView.queueEvent(() -> renderer.rotateBy(dYaw, dPitch));
                    return true;
                }
                return false;
            }
        });

        ScaleGestureDetector scaleDetector = new ScaleGestureDetector(this, new ScaleGestureDetector.SimpleOnScaleGestureListener() {
            @Override
            public boolean onScale(@NonNull ScaleGestureDetector detector) {
                final float factor = detector.getScaleFactor();
                glSurfaceView.queueEvent(() -> renderer.scaleBy(factor));
                return true;
            }
        });

        glSurfaceView.setOnTouchListener((v, event) -> {
            scaleDetector.onTouchEvent(event);
            if (!scaleDetector.isInProgress()) {
                gestureDetector.onTouchEvent(event);
            }
            return true;
        });
    }

    private void setupCatalogAndButtons(List<Molecule> molecules, List<ChemicalReaction> reactions) {
        catalogAdapter = new CatalogAdapter(molecules, reactions, new CatalogAdapter.SelectionListener() {
            @Override
            public void onMoleculeSelected(Molecule molecule, int position) {
                selectedMolecule = molecule;
                glSurfaceView.queueEvent(() -> renderer.setSelectedMolecule(molecule));
                refreshInfoCard();
                updateTapPromptVisibility();
            }

            @Override
            public void onReactionSelected(ChemicalReaction reaction, int position) {
                selectedReaction = reaction;
                glSurfaceView.queueEvent(() -> renderer.setSelectedReaction(reaction));
                btnRunReaction.setText(R.string.action_run_reaction);
                refreshInfoCard();
                updateTapPromptVisibility();
            }
        });

        catalogRecyclerView.setLayoutManager(new LinearLayoutManager(this, LinearLayoutManager.HORIZONTAL, false));
        catalogRecyclerView.setAdapter(catalogAdapter);

        btnModeMolecules.setOnClickListener(v -> switchMode(AppMode.MOLECULES));
        btnModeReactions.setOnClickListener(v -> switchMode(AppMode.REACTIONS));

        btnRunReaction.setOnClickListener(v -> {
            glSurfaceView.queueEvent(() -> renderer.triggerReaction());
            btnRunReaction.setText(R.string.action_replay_reaction);
        });

        findViewById(R.id.btn_reset_reaction).setOnClickListener(v -> {
            glSurfaceView.queueEvent(() -> renderer.resetReaction());
            btnRunReaction.setText(R.string.action_run_reaction);
        });

        btnAutoRotate.setOnClickListener(v -> {
            autoRotateEnabled = !autoRotateEnabled;
            glSurfaceView.queueEvent(() -> renderer.setAutoRotate(autoRotateEnabled));
            int tint = ContextCompat.getColor(this, autoRotateEnabled ? R.color.accent_cyan : R.color.text_muted);
            btnAutoRotate.setImageTintList(ColorStateList.valueOf(tint));
        });

        btnReposition.setOnClickListener(v -> {
            glSurfaceView.queueEvent(() -> renderer.clearPlacement());
        });

        btnToggleInfo.setOnClickListener(v -> {
            infoCardVisible = !infoCardVisible;
            infoCard.setVisibility(infoCardVisible ? View.VISIBLE : View.GONE);
            int tint = ContextCompat.getColor(this, infoCardVisible ? R.color.accent_cyan : R.color.text_muted);
            btnToggleInfo.setImageTintList(ColorStateList.valueOf(tint));
        });

        btnToggleAr3d.setOnClickListener(v -> {
            userForced3dMode = !userForced3dMode;
            if (userForced3dMode) {
                enable3dLabFallback();
            } else {
                ensureCameraAndArSession();
            }
        });

        findViewById(R.id.btn_grant_camera).setOnClickListener(v ->
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA));

        findViewById(R.id.btn_use_3d_lab).setOnClickListener(v -> {
            permissionBanner.setVisibility(View.GONE);
            userForced3dMode = true;
            enable3dLabFallback();
        });
    }

    private void switchMode(AppMode newMode) {
        if (currentMode == newMode) {
            return;
        }
        currentMode = newMode;
        catalogAdapter.setMode(newMode);
        glSurfaceView.queueEvent(() -> renderer.setAppMode(newMode));
        updateModeButtons();
        refreshInfoCard();
        updateTapPromptVisibility();
    }

    private void updateModeButtons() {
        int cyan = ContextCompat.getColor(this, R.color.accent_cyan);
        int darkText = ContextCompat.getColor(this, R.color.lab_bg);
        int slate = ContextCompat.getColor(this, R.color.hud_surface_elevated);
        int lightText = ContextCompat.getColor(this, R.color.text_secondary);

        boolean molMode = currentMode == AppMode.MOLECULES;
        btnModeMolecules.setBackgroundTintList(ColorStateList.valueOf(molMode ? cyan : slate));
        btnModeMolecules.setTextColor(molMode ? darkText : lightText);

        btnModeReactions.setBackgroundTintList(ColorStateList.valueOf(molMode ? slate : cyan));
        btnModeReactions.setTextColor(molMode ? lightText : darkText);
    }

    private void refreshInfoCard() {
        if (currentMode == AppMode.MOLECULES) {
            tvInfoTitle.setText(selectedMolecule.name + "  (" + selectedMolecule.formula + ")");
            tvInfoBadge.setText(selectedMolecule.geometryName + " \u2022 " + selectedMolecule.bondAngle);
            tvInfoMeta.setText(selectedMolecule.getBondSummary() + "  \u2022  "
                    + selectedMolecule.molarMass + "  \u2022  " + selectedMolecule.polarity);
            tvInfoDescription.setText(selectedMolecule.description);

            elementLegendRow.setVisibility(View.VISIBLE);
            reactionControlsRow.setVisibility(View.GONE);
            populateElementLegend(selectedMolecule);
        } else {
            tvInfoTitle.setText(selectedReaction.equation);
            tvInfoBadge.setText(selectedReaction.energyTag);
            tvInfoMeta.setText(getString(R.string.phase_reactants));
            tvInfoDescription.setText(selectedReaction.summary);

            elementLegendRow.setVisibility(View.GONE);
            reactionControlsRow.setVisibility(View.VISIBLE);
        }
    }

    private void populateElementLegend(Molecule molecule) {
        elementLegendRow.removeAllViews();
        float density = getResources().getDisplayMetrics().density;
        int dotSize = Math.round(12 * density);

        for (Element element : molecule.getUniqueElements()) {
            LinearLayout chip = new LinearLayout(this);
            chip.setOrientation(LinearLayout.HORIZONTAL);
            chip.setGravity(android.view.Gravity.CENTER_VERTICAL);
            LinearLayout.LayoutParams chipLp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT);
            chipLp.setMarginEnd(Math.round(12 * density));
            chip.setLayoutParams(chipLp);

            View dot = new View(this);
            LinearLayout.LayoutParams dotLp = new LinearLayout.LayoutParams(dotSize, dotSize);
            dotLp.setMarginEnd(Math.round(5 * density));
            dot.setLayoutParams(dotLp);
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(element.colorArgb);
            circle.setStroke(Math.round(1 * density), 0xAA94A3B8);
            dot.setBackground(circle);

            TextView label = new TextView(this);
            label.setText(element.symbol + " (" + element.name + ")");
            label.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            label.setTextSize(11.5f);

            chip.addView(dot);
            chip.addView(label);
            elementLegendRow.addView(chip);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (userForced3dMode) {
            enable3dLabFallback();
        } else {
            ensureCameraAndArSession();
        }
        glSurfaceView.onResume();
        displayRotationHelper.onResume();
    }

    @Override
    protected void onPause() {
        super.onPause();
        displayRotationHelper.onPause();
        glSurfaceView.onPause();
        if (arSession != null) {
            arSession.pause();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (arSession != null) {
            arSession.close();
            arSession = null;
        }
    }

    private void ensureCameraAndArSession() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA)
                != PackageManager.PERMISSION_GRANTED) {
            enable3dLabFallback();
            if (!hasRequestedCameraOnce) {
                hasRequestedCameraOnce = true;
                cameraPermissionLauncher.launch(Manifest.permission.CAMERA);
            } else {
                permissionBanner.setVisibility(View.VISIBLE);
            }
            return;
        }
        permissionBanner.setVisibility(View.GONE);
        initializeArSessionIfPossible();
    }

    private void initializeArSessionIfPossible() {
        try {
            if (arSession == null) {
                ArCoreApk.Availability availability = ArCoreApk.getInstance().checkAvailability(this);
                if (availability.isUnsupported()) {
                    enable3dLabFallback();
                    return;
                }

                ArCoreApk.InstallStatus installStatus =
                        ArCoreApk.getInstance().requestInstall(this, !arInstallRequested);
                if (installStatus == ArCoreApk.InstallStatus.INSTALL_REQUESTED) {
                    arInstallRequested = true;
                    return;
                }

                arSession = new Session(this);
                Config config = new Config(arSession);
                config.setPlaneFindingMode(Config.PlaneFindingMode.HORIZONTAL);
                config.setInstantPlacementMode(Config.InstantPlacementMode.LOCAL_Y_UP);
                config.setLightEstimationMode(Config.LightEstimationMode.AMBIENT_INTENSITY);
                config.setUpdateMode(Config.UpdateMode.LATEST_CAMERA_IMAGE);
                arSession.configure(config);
            }

            arSession.resume();
            renderer.setSession(arSession);
            renderer.setLab3dMode(false);
            btnToggleAr3d.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.text_primary)));
            btnReposition.setVisibility(View.VISIBLE);
        } catch (UnavailableException | CameraNotAvailableException | RuntimeException ex) {
            enable3dLabFallback();
        }
    }

    private void enable3dLabFallback() {
        if (arSession != null) {
            try {
                arSession.pause();
            } catch (Exception ignored) {
            }
        }
        renderer.setLab3dMode(true);
        btnToggleAr3d.setImageTintList(ColorStateList.valueOf(ContextCompat.getColor(this, R.color.accent_cyan)));
        btnReposition.setVisibility(View.GONE);
        tvTapPrompt.setVisibility(View.GONE);
    }

    @Override
    public void onSurfaceStatusChanged(SurfaceStatus status) {
        runOnUiThread(() -> {
            int dotColor;
            int textRes;
            switch (status) {
                case PLANE_READY:
                    dotColor = R.color.accent_emerald;
                    textRes = R.string.status_plane_ready;
                    break;
                case INSTANT_READY:
                    dotColor = R.color.accent_cyan;
                    textRes = R.string.status_instant_ready;
                    break;
                case PLACED:
                    dotColor = R.color.accent_cyan;
                    textRes = R.string.status_placed;
                    break;
                case LAB_3D_MODE:
                    dotColor = R.color.accent_emerald;
                    textRes = R.string.status_lab_3d;
                    break;
                case SCANNING:
                default:
                    dotColor = R.color.accent_amber;
                    textRes = R.string.status_scanning;
                    break;
            }
            tvArStatus.setText(textRes);
            GradientDrawable dotBg = (GradientDrawable) statusDot.getBackground().mutate();
            dotBg.setColor(ContextCompat.getColor(this, dotColor));
            updateTapPromptVisibility(status);
        });
    }

    private void updateTapPromptVisibility() {
        if (renderer == null || renderer.hasPlacedAnchor()) {
            tvTapPrompt.setVisibility(View.GONE);
        } else {
            String targetName = currentMode == AppMode.MOLECULES ? selectedMolecule.formula : selectedReaction.title;
            tvTapPrompt.setText(getString(R.string.tap_to_place_format, targetName));
            tvTapPrompt.setVisibility(View.VISIBLE);
        }
    }

    private void updateTapPromptVisibility(SurfaceStatus status) {
        if (status == SurfaceStatus.PLANE_READY || status == SurfaceStatus.INSTANT_READY) {
            String targetName = currentMode == AppMode.MOLECULES ? selectedMolecule.formula : selectedReaction.title;
            tvTapPrompt.setText(getString(R.string.tap_to_place_format, targetName));
            tvTapPrompt.setVisibility(View.VISIBLE);
        } else {
            tvTapPrompt.setVisibility(View.GONE);
        }
    }

    @Override
    public void onReactionPhaseChanged(ReactionPhase phase, boolean isAnimating) {
        runOnUiThread(() -> {
            if (currentMode != AppMode.REACTIONS) {
                return;
            }
            switch (phase) {
                case COMBINING:
                    tvInfoMeta.setText(R.string.phase_combining);
                    break;
                case PRODUCTS:
                    tvInfoMeta.setText(R.string.phase_products);
                    break;
                case REACTANTS:
                default:
                    tvInfoMeta.setText(R.string.phase_reactants);
                    break;
            }
        });
    }
}
