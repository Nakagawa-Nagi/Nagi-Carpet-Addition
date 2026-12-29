package dev.nagi.carpet.mixin;

import dev.nagi.carpet.NagiSettings;
import dev.nagi.carpet.PearlTickets;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;
import java.util.function.Predicate;

@Mixin(EntitySelector.class)
abstract class EntitySelectorMixin {
    @Accessor("type")
    protected abstract EntityTypeTest<Entity, ?> nagi$filter();

    @Inject(method = "addEntities", at = @At("RETURN"), require = 1)
    private void nagi$includeHiddenPearls(
            List<Entity> list,
            ServerLevel level,
            Vec3 pos,
            Predicate<Entity> predicate,
            CallbackInfo ci) {
        if (NagiSettings.NEnderPearlChunkLoading && this.nagi$filter() == EntityType.ENDER_PEARL) {
            PearlTickets.appendHidden(level, predicate, list);
        }
    }
}
