package dev.nagi.carpet.mixin;

import dev.nagi.carpet.PearlTickets;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.BooleanSupplier;

@Mixin(ServerLevel.class)
abstract class ServerWorldMixin {
    @Inject(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;tickBlockEntities()V"),
            require = 1
    )
    private void nagi$finishFlights(BooleanSupplier haveTime, CallbackInfo ci) {
        PearlTickets.finishFlights((ServerLevel) (Object) this);
    }
}
