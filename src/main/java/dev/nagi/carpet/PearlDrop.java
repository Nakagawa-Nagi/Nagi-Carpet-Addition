package dev.nagi.carpet;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.phys.Vec3;

public final class PearlDrop {
    private static final double FAST_Y = -200.0;
    private static final double DRAG = (double) 0.99F;
    private static final double GRAVITY = (double) 0.03F;

    private final long revision = NagiSettings.dropRevision;
    private int consecutive;
    private long time;
    private Vec3 position;
    private Vec3 motion;
    private boolean accelerated;

    private PearlDrop() {
    }

    private static long rounded(double value) {
        return value < 0.0 ? -Math.round(-value * 10000.0) : Math.round(value * 10000.0);
    }

    private static boolean sameXZ(Vec3 a, Vec3 b) {
        return rounded(a.x) == rounded(b.x) && rounded(a.z) == rounded(b.z);
    }

    public static PearlDrop begin(ServerLevel level, ThrownEnderpearl pearl, PearlDrop state) {
        Vec3 pos = pearl.position();
        Vec3 vel = pearl.getDeltaMovement();
        int delay = NagiSettings.NDropUnlimitedSpeed;
        if (delay <= 0
                || !pearl.isAlive()
                || vel.y >= 0.0
                || pearl.isInWater()
                || pearl.isPassenger()
                || pearl.isVehicle()
                || pos.y + FAST_Y < (double) (level.getMaxBuildHeight() + 2)) {
            return null;
        }

        long now = level.getGameTime();
        if (state == null || state.revision != NagiSettings.dropRevision) {
            state = new PearlDrop();
        }
        if (state.time + 1L != now || !pos.equals(state.position) || !vel.equals(state.motion)) {
            state.consecutive = 0;
        }
        state.time = now;
        state.position = pos;
        state.motion = vel;
        state.accelerated = false;

        if (state.consecutive < delay || vel.y <= FAST_Y) {
            return state;
        }

        Vec3 fastVel = new Vec3(vel.x, FAST_Y, vel.z);
        Vec3 endPos = pos.add(fastVel);
        if (!sameXZ(pos, endPos)
                || ProjectileUtil.getEntityHitResult(
                        level,
                        pearl,
                        pos,
                        endPos,
                        pearl.getBoundingBox().expandTowards(fastVel).inflate(1.0),
                        entity -> !entity.isSpectator() && entity.isAlive() && entity.isPickable()) != null) {
            return state;
        }

        state.accelerated = true;
        pearl.setDeltaMovement(fastVel);
        return state;
    }

    public void finish(ThrownEnderpearl pearl) {
        Vec3 endPos = pearl.position();
        if (this.accelerated) {
            Vec3 currentVel = pearl.getDeltaMovement();
            double gravity = pearl.isNoGravity() ? 0.0 : GRAVITY;
            if (currentVel.y == FAST_Y * DRAG - gravity) {
                pearl.setDeltaMovement(currentVel.x, this.motion.y * DRAG - gravity, currentVel.z);
            }
        }
        if (endPos.y < this.position.y && sameXZ(this.position, endPos)) {
            if (this.consecutive < NagiSettings.NDropUnlimitedSpeed) {
                this.consecutive++;
            }
        } else {
            this.consecutive = 0;
        }
        this.position = endPos;
        this.motion = pearl.getDeltaMovement();
    }
}
