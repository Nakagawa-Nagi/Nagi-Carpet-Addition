package dev.nagi.carpet.mixin;

import carpet.settings.ParsedRule;
import carpet.settings.SettingsManager;
import carpet.utils.Translations;
import dev.nagi.carpet.NagiSettings;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.TextComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = SettingsManager.class, remap = false)
abstract class DropSettingMixin {
    @Inject(method = {"setRule", "setDefault"}, at = @At("HEAD"), cancellable = true, require = 0)
    private void nagi$validateDrop(CommandSourceStack source, ParsedRule<?> rule, String value, CallbackInfoReturnable<Integer> cir) {
        if (!"NDropUnlimitedSpeed".equals(rule.name) || rule.field.getDeclaringClass() != NagiSettings.class) {
            return;
        }
        try {
            if (Integer.parseInt(value) >= 0) {
                return;
            }
        } catch (NumberFormatException ignored) {
        }
        source.sendFailure(new TextComponent(Translations.tr(
                "nagi.error.drop_invalid",
                "NDropUnlimitedSpeed must be an integer from 0 to 2147483647 (0 disables fast drop).")));
        cir.setReturnValue(0);
    }
}
