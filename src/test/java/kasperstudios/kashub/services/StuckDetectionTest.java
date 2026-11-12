package kasperstudios.kashub.services;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Stuck detection failed twice before it worked, so the decision logic is pinned here as a pure
 * function rather than only being observable by standing in a hole in-game.
 * <p>
 * First attempt measured per-tick displacement. That never armed: a player wedged against a block
 * keeps jumping, and a jump moves far more than the 0.05-block threshold every tick, so the counter
 * reset constantly and the bot stood there forever. The working rule measures progress towards the
 * target instead.
 */
class StuckDetectionTest {

    /** Mirrors the rule in {@code PathfindingService.tick()}. */
    private static final class Detector {
        static final int THRESHOLD = 40;
        double best = Double.MAX_VALUE;
        int ticks = 0;

        /** @return true when the caller should re-plan */
        boolean observe(double distToTargetSq) {
            if (distToTargetSq < best - 0.01) {
                best = distToTargetSq;
                ticks = 0;
            } else {
                ticks++;
            }
            if (ticks >= THRESHOLD) {
                ticks = 0;
                return true;
            }
            return false;
        }
    }

    @Test
    void bouncingInPlaceCountsAsStuck() {
        Detector d = new Detector();
        // Jumping on the spot: distance oscillations of a real bounce, never getting closer.
        boolean tripped = false;
        for (int i = 0; i < Detector.THRESHOLD * 3; i++) {
            tripped |= d.observe(100.0 + (i % 2 == 0 ? 0.5 : 0.0));
        }
        assertTrue(tripped, "a player bouncing against a wall must be detected as making no progress");
    }

    @Test
    void steadyProgressIsNotStuck() {
        Detector d = new Detector();
        boolean tripped = false;
        for (int i = 0; i < 200; i++) {
            tripped |= d.observe(1000.0 - i);      // closing in every tick
        }
        assertFalse(tripped, "walking towards the target must never trigger re-planning");
    }

    @Test
    void driftAwayFromTargetStillTrips() {
        Detector d = new Detector();
        boolean tripped = false;
        for (int i = 0; i < Detector.THRESHOLD * 3; i++) {
            tripped |= d.observe(100.0 + i);       // pushed away, never closer
        }
        assertTrue(tripped);
    }

    @Test
    void tinyNoiseWithinToleranceDoesNotReset() {
        Detector d = new Detector();
        // Sub-0.01 jitter must not be treated as progress, otherwise a trembling player never trips.
        boolean tripped = false;
        for (int i = 0; i < Detector.THRESHOLD * 3; i++) {
            tripped |= d.observe(100.0 + (i % 2 == 0 ? 0.005 : 0.0));
        }
        assertTrue(tripped);
    }
}
