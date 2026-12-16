package org.telegram.ui.Components;

import android.provider.Settings;
import android.view.animation.Interpolator;

import androidx.dynamicanimation.animation.SpringForce;

import org.telegram.messenger.ApplicationLoader;

/**
 * The client's spring profiles, one source of truth for every animation.
 *
 * The same numbers drive the design prototype (as CSS linear() curves), so
 * motion on the device matches what was signed off. Each profile is a damped
 * spring: stiffness k, damping c, mass m. Android's SpringForce takes stiffness
 * per unit mass and a damping ratio, which {@link #force()} derives.
 */
public enum Motion {

    /** Buttons, toggles, a new reaction chip: quick, a 6% overshoot. */
    SNAPPY(350f, 22f, 0.8f),
    /** Sheets, swipe-back, a bubble settling after a drag: weight, no wobble. */
    SHEET(250f, 27f, 1f),
    /** Reaction bar, message menu: a 5% overshoot that shows where it came from. */
    SPATIAL(220f, 20f, 1f),
    /**
     * Chat list reflow (new message, items moving). Stiffer than SHEET so it
     * settles inside the list animator's existing 250 ms: it reaches 90% of the
     * way at 162 ms against the old curve's 175 ms, and stays within 0.5% from
     * 249 ms, so list batching timing is unchanged.
     */
    LIST(420f, 36f, 1f);

    public final float stiffness;
    public final float damping;
    public final float mass;

    Motion(float stiffness, float damping, float mass) {
        this.stiffness = stiffness;
        this.damping = damping;
        this.mass = mass;
    }

    /** Damping ratio: below 1 it overshoots, at 1 it is critically damped. */
    public float dampingRatio() {
        return (float) (damping / (2.0 * Math.sqrt(stiffness * mass)));
    }

    /** A SpringForce with this profile, for SpringAnimation. */
    public SpringForce force() {
        return new SpringForce()
                .setStiffness(stiffness / mass)
                .setDampingRatio(dampingRatio());
    }

    /**
     * An Interpolator tracing this spring over {@code durationMs}, for code that
     * runs on a fixed-length animator (ValueAnimator, ViewPropertyAnimator).
     */
    public Interpolator interpolator(long durationMs) {
        return new SpringInterpolator(stiffness, damping, mass, durationMs);
    }

    /**
     * True when the user turned animations off in system settings. Callers swap
     * movement for a short fade then.
     */
    public static boolean reduceMotion() {
        try {
            return Settings.Global.getFloat(ApplicationLoader.applicationContext.getContentResolver(),
                    Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
        } catch (Exception e) {
            return false;
        }
    }
}
