package dev.nagi.carpet;

import carpet.helpers.TickSpeed;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;

public final class PearlTickets {
    private static final int TIMEOUT = 40;
    private static final int REFRESH_AFTER = 39;
    private static final int MAX_RETRIES = 7;
    private static final int MAX_WAIT = 313;
    private static final int MAX_PENDING = 4;
    private static final double FAST = 4.0;
    private static final double MAX_LOOKAHEAD = 1024.0;

    private static final TicketType<ChunkPos> NORMAL = TicketType.create(
            "nagi_ender_pearl", Comparator.comparingLong(ChunkPos::toLong), TIMEOUT);
    private static final TicketType<ChunkPos> TRANSIT = TicketType.create(
            "nagi_transit", Comparator.comparingLong(ChunkPos::toLong), 3);

    private enum Mode {
        NORMAL,
        TRANSIT,
        SKY
    }

    private static final class Flight {
        ChunkPos pos;
        Mode mode;
        long tick;
        long refreshed;
        boolean waiting;
        int retries;
        int prepared;
        long progress;
    }

    private static final Map<ThrownEnderpearl, Flight> ACTIVE = new WeakHashMap<>();

    private PearlTickets() {
    }

    private static boolean eligible(ThrownEnderpearl pearl) {
        return pearl != null && pearl.isAlive() && pearl.getOwner() instanceof ServerPlayer;
    }

    private static Mode mode(ServerLevel level, ThrownEnderpearl pearl) {
        if (pearl.isPassenger() || pearl.isVehicle() || pearl.isNoGravity() || pearl.isInWater()) {
            return Mode.NORMAL;
        }
        Vec3 vel = pearl.getDeltaMovement();
        if (pearl.getY() + Math.min(0.0, vel.y) >= (double) (level.getMaxBuildHeight() + 2)) {
            return Mode.SKY;
        }
        double horizSq = vel.x * vel.x + vel.z * vel.z;
        return horizSq >= FAST * FAST && horizSq <= MAX_LOOKAHEAD * MAX_LOOKAHEAD ? Mode.TRANSIT : Mode.NORMAL;
    }

    public static void afterTick(ServerLevel level, ThrownEnderpearl pearl) {
        if (!eligible(pearl)) {
            ACTIVE.remove(pearl);
            return;
        }
        Flight flight = ACTIVE.computeIfAbsent(pearl, ignored -> new Flight());
        ChunkPos pos = pearl.chunkPosition();
        Mode currentMode = mode(level, pearl);
        boolean changed = currentMode != flight.mode || !pos.equals(flight.pos);
        flight.pos = pos;
        flight.tick = level.getGameTime();
        flight.mode = currentMode;
        flight.waiting = changed;
        flight.retries = 0;
        flight.prepared = 0;
        flight.progress = flight.tick;
        level.resetEmptyTime();
        if (currentMode == Mode.SKY) {
            return;
        }
        if (currentMode == Mode.TRANSIT) {
            transit(level, pos);
        } else if (changed || flight.tick - flight.refreshed >= REFRESH_AFTER || flight.tick < flight.refreshed) {
            refresh(level, flight);
        }
    }

    private static void refresh(ServerLevel level, Flight flight) {
        level.resetEmptyTime();
        level.getChunkSource().addRegionTicket(NORMAL, flight.pos, 2, flight.pos);
        flight.refreshed = level.getGameTime();
    }

    private static void transit(ServerLevel level, ChunkPos pos) {
        level.getChunkSource().addRegionTicket(TRANSIT, pos, 0, pos);
    }

    static void clear() {
        ACTIVE.clear();
    }

    static void maintainArrivals(MinecraftServer server) {
        if (ACTIVE.isEmpty()) {
            return;
        }
        if (!NagiSettings.NEnderPearlChunkLoading) {
            clear();
            return;
        }
        Iterator<Map.Entry<ThrownEnderpearl, Flight>> iterator = ACTIVE.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<ThrownEnderpearl, Flight> entry = iterator.next();
            ThrownEnderpearl pearl = entry.getKey();
            Flight flight = entry.getValue();
            if (!eligible(pearl)
                    || !(pearl.level instanceof ServerLevel)
                    || ((ServerLevel) pearl.level).getServer() != server
                    || !flight.pos.equals(pearl.chunkPosition())) {
                iterator.remove();
                continue;
            }
            ServerLevel level = (ServerLevel) pearl.level;
            long now = level.getGameTime();
            if (now - flight.progress > MAX_WAIT) {
                iterator.remove();
                continue;
            }
            if (flight.mode == Mode.TRANSIT) {
                if (now != flight.tick) {
                    transit(level, flight.pos);
                }
            } else if (flight.mode == Mode.NORMAL
                    && flight.waiting
                    && now - flight.refreshed >= REFRESH_AFTER
                    && flight.retries < MAX_RETRIES) {
                refresh(level, flight);
                flight.retries++;
            }
        }
    }

    public static void appendHidden(ServerLevel level, Predicate<Entity> predicate, List<Entity> list) {
        if (!level.getServer().isSameThread() || ACTIVE.isEmpty()) {
            return;
        }
        for (ThrownEnderpearl pearl : new ArrayList<>(ACTIVE.keySet())) {
            if (pearl != null
                    && pearl.isAlive()
                    && pearl.tickCount > 0
                    && pearl.level == level
                    && level.getEntity(pearl.getUUID()) == null
                    && !list.contains(pearl)
                    && predicate.test(pearl)) {
                list.add(pearl);
            }
        }
    }

    public static boolean protects(PersistentEntitySectionManager<?> manager, long chunkPos) {
        if (ACTIVE.isEmpty() || !NagiSettings.NEnderPearlChunkLoading) {
            return false;
        }
        for (Map.Entry<ThrownEnderpearl, Flight> entry : ACTIVE.entrySet()) {
            Flight flight = entry.getValue();
            if (flight.mode == Mode.NORMAL && !flight.waiting) {
                continue;
            }
            if (flight.pos.toLong() != chunkPos) {
                continue;
            }
            ThrownEnderpearl pearl = entry.getKey();
            if (pearl != null && pearl.isAlive() && manager.isLoaded(pearl.getUUID())) {
                return true;
            }
        }
        return false;
    }

    public static void finishFlights(ServerLevel level) {
        if (ACTIVE.isEmpty() || !NagiSettings.NEnderPearlChunkLoading || !TickSpeed.process_entities) {
            return;
        }
        for (ThrownEnderpearl pearl : new ArrayList<>(ACTIVE.keySet())) {
            Flight flight = ACTIVE.get(pearl);
            if (flight == null
                    || flight.mode == Mode.NORMAL
                    || flight.tick == level.getGameTime()
                    || pearl.level != level
                    || !eligible(pearl)
                    || pearl.isPassenger()
                    || !flight.pos.equals(pearl.chunkPosition())) {
                continue;
            }
            if (level.isPositionEntityTicking(pearl.blockPosition())) {
                continue;
            }
            level.resetEmptyTime();
            if (mode(level, pearl) != flight.mode) {
                afterTick(level, pearl);
                continue;
            }
            if (flight.mode == Mode.TRANSIT && !ready(level, pearl, flight)) {
                continue;
            }
            level.guardEntityTick(level::tickNonPassenger, pearl);
        }
    }

    private static boolean ready(ServerLevel level, ThrownEnderpearl pearl, Flight flight) {
        Vec3 pos = pearl.position();
        Vec3 vel = pearl.getDeltaMovement();
        double startT = 0.0;
        double endT = 1.0;
        if (pos.y >= (double) level.getMaxBuildHeight() && pos.y + vel.y >= (double) level.getMaxBuildHeight()) {
            return level.areEntitiesLoaded(flight.pos.toLong());
        }
        if (pos.y >= (double) level.getMaxBuildHeight()) {
            startT = ((double) level.getMaxBuildHeight() - pos.y) / vel.y;
        }
        if (pos.y + vel.y >= (double) level.getMaxBuildHeight()) {
            endT = ((double) level.getMaxBuildHeight() - pos.y) / vel.y;
        }
        Vec3 from = pos.add(vel.scale(startT)).multiply(0.0625, 0.0, 0.0625);
        Vec3 to = pos.add(vel.scale(endT)).multiply(0.0625, 0.0, 0.0625);

        int[] counts = new int[2];
        BlockGetter.traverseBlocks(
                from,
                to,
                level,
                (serverLevel, blockPos) -> {
                    ChunkPos cp = new ChunkPos(blockPos.getX(), blockPos.getZ());
                    transit(serverLevel, cp);
                    if (serverLevel.getChunkSource().getChunkNow(cp.x, cp.z) != null
                            && serverLevel.areEntitiesLoaded(cp.toLong())) {
                        counts[1]++;
                    } else if (++counts[0] >= MAX_PENDING) {
                        return Boolean.FALSE;
                    }
                    return null;
                },
                serverLevel -> Boolean.TRUE);

        if (counts[1] > flight.prepared) {
            flight.prepared = counts[1];
            flight.progress = level.getGameTime();
        }
        return counts[0] == 0 && level.areEntitiesLoaded(flight.pos.toLong());
    }
}
