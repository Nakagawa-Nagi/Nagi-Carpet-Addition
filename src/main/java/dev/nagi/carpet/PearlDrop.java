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
    private double anchorX;
    private double anchorZ;
    private boolean hasAnchor;
    private boolean accelerated;

    private PearlDrop() {
    }

    private static boolean withinPrecision(double x, double z, double refX, double refZ) {
        double precision = NagiSettings.nEnderPearlDropPrecision;
        if (precision <= 0.0) {
            return x == refX && z == refZ;
        }
        return Math.abs(x - refX) <= precision && Math.abs(z - refZ) <= precision;
    }

    private void resetAnchor(Vec3 pos) {
        this.consecutive = 0;
        this.anchorX = pos.x;
        this.anchorZ = pos.z;
        this.hasAnchor = true;
    }

    public static PearlDrop begin(ServerLevel level, ThrownEnderpearl pearl, PearlDrop state) {
        Vec3 pos = pearl.position();
        Vec3 vel = pearl.getDeltaMovement();
        int delay = NagiSettings.nEnderPearlDropUnlimitedSpeed;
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
        if (!state.hasAnchor || state.time + 1L != now || !pos.equals(state.position) || !vel.equals(state.motion)) {
            state.resetAnchor(pos);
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
        if (!withinPrecision(endPos.x, endPos.z, state.anchorX, state.anchorZ)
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
        if (endPos.y < this.position.y && withinPrecision(endPos.x, endPos.z, this.anchorX, this.anchorZ)) {
            if (this.consecutive < NagiSettings.nEnderPearlDropUnlimitedSpeed) {
                this.consecutive++;
            }
        } else {
            this.resetAnchor(endPos);
        }
        this.position = endPos;
        this.motion = pearl.getDeltaMovement();
    }
}
