package dev.nagi.carpet.mixin;

import dev.nagi.carpet.NagiSettings;
import dev.nagi.carpet.PearlDrop;
import dev.nagi.carpet.PearlTickets;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ThrownEnderpearl.class)
abstract class EnderPearlEntityMixin {
    @Unique
    private PearlDrop nagi$drop;

    @Inject(method = "tick", at = @At("HEAD"), require = 1)
    private void nagi$beforePearlTick(CallbackInfo ci) {
        ThrownEnderpearl pearl = (ThrownEnderpearl) (Object) this;
        this.nagi$drop = NagiSettings.nEnderPearlDropUnlimitedSpeed > 0 && pearl.level instanceof ServerLevel
                ? PearlDrop.begin((ServerLevel) pearl.level, pearl, this.nagi$drop)
                : null;
    }

    @Inject(method = "tick", at = @At("RETURN"), require = 1)
    private void nagi$afterPearlTick(CallbackInfo ci) {
        ThrownEnderpearl pearl = (ThrownEnderpearl) (Object) this;
        if (this.nagi$drop != null) {
            this.nagi$drop.finish(pearl);
        }
        if (!NagiSettings.nEnderPearlChunkLoading) {
            return;
        }
        if (pearl.level instanceof ServerLevel) {
            PearlTickets.afterTick((ServerLevel) pearl.level, pearl);
        }
    }
}
