package com.aeroshide.specspoof;

import com.aeroshide.specspoof.config.DataHolder;
import java.lang.ref.WeakReference;
import java.lang.reflect.Method;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicLong;
import net.minecraft.client.Minecraft;
import net.minecraft.util.debugchart.LocalSampleLogger;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * NeedMoreFPS realistic FPS display model.
 *
 * Instead of a constant value +/- jitter, the displayed FPS is driven by a
 * continuous "load score" sampled from real game state:
 *   - entities near the player (players/NPCs weighted most), scaled by
 *     distance and by whether they are in front of the camera, so turning
 *     away from a crowd raises the FPS again
 *   - player speed (fast flight / elytra) and chunk-border crossing rate
 *     (chunk loading churn)
 *   - block entities in nearby chunks and particle count (best effort)
 *   - render distance
 *   - the real FPS: if the real FPS tanks, the displayed FPS drops too
 *
 * The load score interpolates smoothly between the five user-configured
 * condition values (Peak / No NPCs / Low Crowd / High Crowd / Heavy Load).
 * The displayed value eases toward the target (drops faster than it
 * recovers, like real FPS), has load-proportional noise, and suffers
 * occasional short stutter dips under load / chunk churn.
 *
 * This only changes the displayed number; it does not change real FPS.
 */
public final class FakeFPSManager {
    private static final AtomicLong lastAppliedNano = new AtomicLong(0);
    private static final long HALF_SECOND_NANOS = 500_000_000L;

    private static volatile WeakReference<LocalSampleLogger> registeredFrameLogRef = new WeakReference<>(null);

    // Cached config: the 5 condition values + disable threshold.
    // cachedFps mirrors Peak FPS and is kept for compat checks in mixins.
    public static volatile int cachedFps = 1000;
    private static volatile int fpsPeak = 1000;
    private static volatile int fpsNoNpc = 850;
    private static volatile int fpsLowCrowd = 650;
    private static volatile int fpsHighCrowd = 420;
    private static volatile int fpsHeavy = 300;
    private static volatile int cachedThreshold = 100;

    // Model state
    private static double displayedFps = 0.0;
    private static double currentLoad = 1.0;
    private static long lastUpdateNanos = 0L;
    private static long lastLoadSampleNanos = 0L;

    // Stutter state
    private static long dipEndNanos = 0L;
    private static double dipDepth = 0.0;

    // Chunk churn tracking
    private static long lastChunkKey = Long.MIN_VALUE;
    private static double chunkCrossRate = 0.0;
    private static long lastChunkCrossNanos = 0L;

    private FakeFPSManager() {}

    public static void updateCache() {
        fpsPeak = Math.max(1, DataHolder.getPeakFPS());
        fpsNoNpc = Math.max(1, DataHolder.getNoNpcFPS());
        fpsLowCrowd = Math.max(1, DataHolder.getLowCrowdFPS());
        fpsHighCrowd = Math.max(1, DataHolder.getHighCrowdFPS());
        fpsHeavy = Math.max(1, DataHolder.getHeavyLoadFPS());
        cachedFps = fpsPeak;
        cachedThreshold = DataHolder.getDisableFPSThreshold();
    }

    private static boolean disabled(int actualFps) {
        return cachedFps <= 60 || actualFps < cachedThreshold;
    }

    private static volatile int lastRealFps = -1;
    private static volatile long lastComputeNanos = 0L;
    private static int computeLogCount = 0;

    /** Main entry: returns the current realistic displayed FPS. */
    public static synchronized int getOrComputeFakeFps(int actualFps) {
        lastRealFps = actualFps;
        lastComputeNanos = System.nanoTime();
        if (disabled(actualFps)) {
            if (computeLogCount < 3) {
                computeLogCount++;
                SpecSpoofClient.LOG.info("[NeedMoreFPS] FPS hook called but model OFF: real=" + actualFps
                        + " peak=" + cachedFps + " threshold=" + cachedThreshold
                        + " (raise slider / set Always On if this is not intended)");
            }
            displayedFps = actualFps;
            return actualFps;
        }
        updateModel(actualFps);
        int out = Math.max(1, (int) Math.round(displayedFps));
        if (computeLogCount < 3) {
            computeLogCount++;
            SpecSpoofClient.LOG.info("[NeedMoreFPS] FPS hook active: real=" + actualFps
                    + " displayed=" + out + " load=" + String.format("%.2f", currentLoad)
                    + " peak=" + fpsPeak + " threshold=" + cachedThreshold);
        }
        return out;
    }

    /** For HUD/F3 hooks that may read an already-modified getter value. */
    public static synchronized int getDisplayedFpsForHud(int fallbackActualFps) {
        int actual = (lastRealFps > 0 && System.nanoTime() - lastComputeNanos < 2_000_000_000L)
                ? lastRealFps : fallbackActualFps;
        return getOrComputeFakeFps(actual);
    }

    public static int computeFakeIntFps(int actualFps) {
        return getOrComputeFakeFps(actualFps);
    }

    public static double computeFakeDoubleFps(int actualFps) {
        return getOrComputeFakeFps(actualFps);
    }

    private static void updateModel(int actualFps) {
        long now = System.nanoTime();
        double dt = lastUpdateNanos == 0L ? 0.05
                : Math.min(0.25, Math.max(0.001, (now - lastUpdateNanos) / 1_000_000_000.0));
        lastUpdateNanos = now;

        // Resample the load score ~10x/sec; smoothing runs every call.
        if (now - lastLoadSampleNanos >= 100_000_000L) {
            lastLoadSampleNanos = now;
            double sampled = sampleLoad();
            currentLoad += (sampled - currentLoad) * 0.55;
        }

        double target = interpolateConditions(currentLoad);

        // Real-FPS coupling: a genuinely struggling client drags the
        // displayed number down proportionally (sqrt curve, floored).
        if (actualFps > 0 && actualFps < 300) {
            double factor = Math.max(0.55, Math.min(1.0, Math.sqrt(actualFps / 300.0)));
            target *= factor;
        }

        // Maybe start a stutter dip: more likely under load / chunk churn.
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        if (now >= dipEndNanos) {
            double dipChancePerSecond = 0.04 + currentLoad * 0.10 + chunkCrossRate * 0.05;
            if (rnd.nextDouble() < dipChancePerSecond * dt) {
                dipEndNanos = now + (long) ((120 + rnd.nextInt(200)) * 1_000_000L);
                dipDepth = 0.10 + rnd.nextDouble() * 0.25;
            } else {
                dipDepth = 0.0;
            }
        }
        if (now < dipEndNanos) {
            target *= (1.0 - dipDepth);
        }

        if (displayedFps <= 0.0) {
            displayedFps = target;
            return;
        }

        // Ease toward target: drops fast (~0.35s), recovers slower (~1.1s).
        double tau = target < displayedFps ? 0.35 : 1.1;
        double alpha = 1.0 - Math.exp(-dt / tau);
        displayedFps += (target - displayedFps) * alpha;

        // Load-proportional noise: near-stable at peak, shakier under load.
        double noiseScale = 0.004 + currentLoad * 0.012;
        double noise = (rnd.nextDouble() + rnd.nextDouble() + rnd.nextDouble() - 1.5) / 1.5;
        displayedFps *= (1.0 + noise * noiseScale * Math.min(1.0, dt * 20.0));
        displayedFps = Math.max(1.0, displayedFps);
    }

    /** Piecewise interpolation across the 5 condition anchors (smoothstep). */
    private static double interpolateConditions(double load) {
        double[] anchors = {fpsPeak, fpsNoNpc, fpsLowCrowd, fpsHighCrowd, fpsHeavy};
        double l = Math.max(0.0, Math.min(4.0, load));
        int i = Math.min(3, (int) Math.floor(l));
        double frac = l - i;
        double s = frac * frac * (3.0 - 2.0 * frac);
        return anchors[i] + (anchors[i + 1] - anchors[i]) * s;
    }

    /**
     * Load score 0..4 from live game state.
     * 0 = Peak (sky/wall), 1 = No NPCs, 2 = Low Crowd,
     * 3 = High Crowd, 4 = Heavy Load.
     */
    private static double sampleLoad() {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc == null || mc.level == null || mc.player == null) {
                return 1.0;
            }

            Vec3 eye = mc.player.getEyePosition();
            Vec3 look = mc.player.getLookAngle();

            // Crowd load: entities weighted by type, distance, view direction
            double crowd = 0.0;
            int entityCount = 0;
            for (Entity e : mc.level.entitiesForRendering()) {
                if (e == mc.player) continue;
                double distSq = e.distanceToSqr(eye);
                if (distSq > 96.0 * 96.0) continue;
                double dist = Math.sqrt(distSq);
                double weight = (e instanceof Player) ? 3.0
                        : (e instanceof LivingEntity) ? 1.2 : 0.45;
                double distFactor = 1.0 / (1.0 + dist / 14.0);
                Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
                double len = to.length();
                double dot = len > 0.001 ? look.dot(to.scale(1.0 / len)) : 1.0;
                double viewFactor = 0.25 + 0.75 * Math.max(0.0, (dot + 0.35) / 1.35);
                crowd += weight * distFactor * viewFactor;
                entityCount++;
            }
            double crowdLoad = 2.3 * (1.0 - Math.exp(-crowd / 2.6));

            // Base terrain load; looking at sky/floor drops toward Peak
            float pitch = mc.player.getXRot();
            double base = 0.85;
            if ((pitch < -55.0f || pitch > 72.0f) && entityCount == 0) {
                base = 0.05;
            } else if (pitch < -35.0f || pitch > 55.0f) {
                base = 0.45;
            }

            // Movement / chunk loading churn (fast flight etc.)
            double speed = mc.player.getDeltaMovement().length() * 20.0;
            double speedLoad = Math.max(0.0, Math.min(1.1, (speed - 8.0) / 38.0));

            // Chunk coords from block position (avoids ChunkPos field/method
            // shape differences across 26.x versions).
            int playerChunkX = (int) Math.floor(mc.player.getX() / 16.0);
            int playerChunkZ = (int) Math.floor(mc.player.getZ() / 16.0);
            long chunkKey = (((long) playerChunkX) << 32)
                    ^ (playerChunkZ & 0xffffffffL);
            long now = System.nanoTime();
            if (lastChunkKey != Long.MIN_VALUE && chunkKey != lastChunkKey) {
                double gap = Math.max(0.05, (now - lastChunkCrossNanos) / 1_000_000_000.0);
                double instant = Math.min(6.0, 1.0 / gap);
                chunkCrossRate = chunkCrossRate * 0.6 + instant * 0.4;
                lastChunkCrossNanos = now;
            } else if (lastChunkKey == Long.MIN_VALUE) {
                lastChunkCrossNanos = now;
            }
            lastChunkKey = chunkKey;
            chunkCrossRate *= 0.92;
            double chunkLoad = Math.min(0.9, chunkCrossRate * 0.22);

            // Block entities in nearby chunks (chests, furnaces, signs...)
            double blockEntityLoad = 0.0;
            try {
                // Reflection: getChunk/getBlockEntities shapes vary across
                // 26.x; a rename must not break compilation of the sampler.
                Method getChunk = mc.level.getClass().getMethod("getChunk", int.class, int.class);
                int beCount = 0;
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        Object chunk = getChunk.invoke(mc.level, playerChunkX + dx, playerChunkZ + dz);
                        if (chunk == null) continue;
                        Object blockEntities = chunk.getClass()
                                .getMethod("getBlockEntities").invoke(chunk);
                        if (blockEntities instanceof java.util.Map<?, ?> map) {
                            beCount += map.size();
                        } else if (blockEntities instanceof java.util.Collection<?> col) {
                            beCount += col.size();
                        }
                    }
                }
                blockEntityLoad = Math.min(0.55, beCount / 900.0);
            } catch (Throwable ignored) {
            }

            // Particles (best effort via reflection; API varies)
            double particleLoad = 0.0;
            try {
                // Reflection for the engine field too (name varies by version).
                Object engine = mc.getClass().getField("particleEngine").get(mc);
                for (String name : new String[]{"countParticles", "getParticleCount"}) {
                    try {
                        Method m = engine.getClass().getMethod(name);
                        int count = ((Number) m.invoke(engine)).intValue();
                        particleLoad = Math.min(0.5, count / 6000.0);
                        break;
                    } catch (NoSuchMethodException ignored) {
                    }
                }
            } catch (Throwable ignored) {
            }

            // Render distance pressure
            double renderLoad = 0.0;
            try {
                // Reflection: options/renderDistance accessor shape varies.
                Object options = mc.getClass().getField("options").get(mc);
                Object option = options.getClass().getMethod("renderDistance").invoke(options);
                int rd = ((Number) option.getClass().getMethod("get").invoke(option)).intValue();
                renderLoad = Math.max(0.0, Math.min(0.45, (rd - 8) / 40.0));
            } catch (Throwable ignored) {
            }

            double load = base + crowdLoad + speedLoad + chunkLoad
                    + blockEntityLoad + particleLoad + renderLoad;
            return Math.max(0.0, Math.min(4.0, load));
        } catch (Throwable t) {
            return currentLoad;
        }
    }

    public static boolean shouldApplyFakeNow(long now) {
        return lastAppliedNano.getAndUpdate(last ->
                (now - last >= HALF_SECOND_NANOS) ? now : last
        ) != now;
    }

    /** Frame time consistent with the currently displayed FPS. */
    public static double getMillisecondsPerFrame(double realNanosecondsPerFrame) {
        double realMs = (realNanosecondsPerFrame <= 0.0)
                ? (1000.0 / Math.max(1, cachedFps))
                : realNanosecondsPerFrame / 1_000_000.0;

        int actualFps = (int) Math.round(1000.0 / Math.max(0.000001, realMs));
        if (disabled(actualFps)) {
            return realMs;
        }

        int fakeFps = getOrComputeFakeFps(actualFps);
        if (fakeFps <= 0) {
            return realMs;
        }
        double targetMs = 1000.0 / (double) fakeFps;
        double jitterMs = targetMs * (ThreadLocalRandom.current().nextDouble() - 0.5) * 0.06;
        return Math.max(0.0, targetMs + jitterMs);
    }

    public static void registerFrameLog(LocalSampleLogger instance) {
        registeredFrameLogRef = new WeakReference<>(instance);
    }

    public static void unregisterFrameLog() {
        registeredFrameLogRef = new WeakReference<>(null);
    }

    public static boolean isRegisteredFrameLog(LocalSampleLogger instance) {
        LocalSampleLogger inst = registeredFrameLogRef.get();
        return inst != null && inst == instance;
    }
}
