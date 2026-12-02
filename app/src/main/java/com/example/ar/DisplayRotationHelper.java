package com.example.ar;

import android.content.Context;
import android.hardware.display.DisplayManager;
import android.view.Display;
import android.view.WindowManager;
import com.google.ar.core.Session;

/**
 * Tracks display rotation and surface viewport dimensions to keep ARCore camera geometry aligned.
 */
public final class DisplayRotationHelper implements DisplayManager.DisplayListener {
    private final DisplayManager displayManager;
    private final WindowManager windowManager;
    private boolean viewportChanged;
    private int viewportWidth;
    private int viewportHeight;

    public DisplayRotationHelper(Context context) {
        displayManager = (DisplayManager) context.getSystemService(Context.DISPLAY_SERVICE);
        windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);
    }

    public void onResume() {
        if (displayManager != null) {
            displayManager.registerDisplayListener(this, null);
        }
    }

    public void onPause() {
        if (displayManager != null) {
            displayManager.unregisterDisplayListener(this);
        }
    }

    public void onSurfaceChanged(int width, int height) {
        viewportWidth = width;
        viewportHeight = height;
        viewportChanged = true;
    }

    public void updateSessionIfNeeded(Session session) {
        if (viewportChanged && session != null && windowManager != null) {
            Display display = windowManager.getDefaultDisplay();
            int rotation = display != null ? display.getRotation() : 0;
            session.setDisplayGeometry(rotation, viewportWidth, viewportHeight);
            viewportChanged = false;
        }
    }

    @Override
    public void onDisplayAdded(int displayId) {
    }

    @Override
    public void onDisplayRemoved(int displayId) {
    }

    @Override
    public void onDisplayChanged(int displayId) {
        viewportChanged = true;
    }
}
