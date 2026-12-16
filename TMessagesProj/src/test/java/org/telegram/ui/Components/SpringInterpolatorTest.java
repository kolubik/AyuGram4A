package org.telegram.ui.Components;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class SpringInterpolatorTest {

    /** Numerical reference: semi-implicit Euler, 0.1 ms steps. */
    private static double simulate(double k, double c, double m, double tSeconds) {
        double x = 0, v = 0;
        final double dt = 0.0001;
        for (double t = 0; t < tSeconds; t += dt) {
            final double a = (-k * (x - 1) - c * v) / m;
            v += a * dt;
            x += v * dt;
        }
        return x;
    }

    @Test
    public void closedFormMatchesSimulationForEveryProfile() {
        for (Motion p : Motion.values()) {
            final SpringInterpolator s = new SpringInterpolator(p.stiffness, p.damping, p.mass, 1000);
            for (double t = 0.02; t < 0.6; t += 0.05) {
                assertEquals(p + " at " + t, simulate(p.stiffness, p.damping, p.mass, t), s.position(t), 0.005);
            }
        }
    }

    @Test
    public void startsAtZeroAndEndsExactlyAtOne() {
        for (Motion p : Motion.values()) {
            final SpringInterpolator s = new SpringInterpolator(p.stiffness, p.damping, p.mass, 250);
            assertEquals(0f, s.getInterpolation(0f), 0f);
            assertEquals(1f, s.getInterpolation(1f), 0f);
        }
    }

    @Test
    public void listProfileKeepsPaceWithTheOldCurveIn250ms() {
        final SpringInterpolator list = (SpringInterpolator) Motion.LIST.interpolator(250);
        // The old bezier reached 90% of the way at 175 ms (0.7 of 250 ms).
        assertTrue(list.getInterpolation(0.7f) >= 0.9f);
        // And barely overshoots, so list items do not wobble.
        for (float t = 0f; t <= 1f; t += 0.01f) {
            assertTrue(list.getInterpolation(t) < 1.005f);
        }
    }

    @Test
    public void dampingRatiosMatchTheDesignSpec() {
        assertEquals(0.66, Motion.SNAPPY.dampingRatio(), 0.01);
        assertEquals(0.85, Motion.SHEET.dampingRatio(), 0.01);
        assertEquals(0.67, Motion.SPATIAL.dampingRatio(), 0.01);
        assertEquals(0.88, Motion.LIST.dampingRatio(), 0.01);
    }

    @Test
    public void androidStiffnessIsPerUnitMass() {
        assertEquals(437.5f, Motion.SNAPPY.force().getStiffness(), 0.01f);
        assertEquals(250f, Motion.SHEET.force().getStiffness(), 0.01f);
    }

    @Test
    public void criticalAndOverdampedSpringsStillReachTheTarget() {
        final SpringInterpolator critical = new SpringInterpolator(100f, 20f, 1f, 2000);
        final SpringInterpolator over = new SpringInterpolator(100f, 40f, 1f, 2000);
        assertEquals(1.0, critical.position(2.0), 0.001);
        assertEquals(1.0, over.position(4.0), 0.01);
        assertEquals(simulate(100, 40, 1, 0.3), over.position(0.3), 0.005);
    }
}
