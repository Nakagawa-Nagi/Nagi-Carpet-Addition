package dev.nagi.carpet.mixin;

import dev.nagi.carpet.PearlTickets;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.world.level.entity.EntityAccess;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.function.Consumer;
import java.util.function.LongPredicate;

@Mixin(PersistentEntitySectionManager.class)
abstract class ServerEntityManagerMixin {
    @Unique
    private final LongSet nagi$deferred = new LongOpenHashSet();

    @Invoker("storeChunkSections")
    protected abstract boolean nagi$save(long chunkPos, Consumer<EntityAccess> consumer);

    @Accessor("chunksToUnload")
    protected abstract LongSet nagi$pendingUnloads();

    @Inject(method = "processChunkUnload(J)Z", at = @At("HEAD"), cancellable = true, require = 1)
    private void nagi$saveInFlight(long chunkPos, CallbackInfoReturnable<Boolean> cir) {
        if (!PearlTickets.protects((PersistentEntitySectionManager<?>) (Object) this, chunkPos)) {
            return;
        }
        this.nagi$deferred.add(chunkPos);
        cir.setReturnValue(this.nagi$save(chunkPos, entity -> {
        }));
    }

    @Inject(method = "tick", at = @At("HEAD"), require = 1)
    private void nagi$resumeUnloads(CallbackInfo ci) {
        if (this.nagi$deferred.isEmpty()) {
            return;
        }
        this.nagi$deferred.removeIf((LongPredicate) chunkPos -> {
            if (PearlTickets.protects((PersistentEntitySectionManager<?>) (Object) this, chunkPos)) {
                return false;
            }
            this.nagi$pendingUnloads().add(chunkPos);
            return true;
        });
    }
}
