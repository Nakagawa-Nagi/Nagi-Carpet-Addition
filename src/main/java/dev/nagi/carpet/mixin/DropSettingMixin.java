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
        if (rule.field.getDeclaringClass() != NagiSettings.class) {
            return;
        }
        if ("nEnderPearlDropUnlimitedSpeed".equals(rule.name)) {
            try {
                if (Integer.parseInt(value) >= 0) {
                    return;
                }
            } catch (NumberFormatException ignored) {
            }
            source.sendFailure(new TextComponent(Translations.tr(
                    "nagi.error.drop_invalid",
                    "nEnderPearlDropUnlimitedSpeed must be an integer from 0 to 2147483647 (0 disables fast drop).")));
            cir.setReturnValue(0);
        } else if ("nEnderPearlDropPrecision".equals(rule.name)) {
            try {
                double parsed = Double.parseDouble(value);
                if (NagiSettings.isValidDropPrecision(parsed, value)) {
                    return;
                }
            } catch (NumberFormatException ignored) {
            }
            source.sendFailure(new TextComponent(Translations.tr(
                    "nagi.error.drop_precision_invalid",
                    "nEnderPearlDropPrecision must be 0 (full precision) or a number from 1e-16 to 1.0.")));
            cir.setReturnValue(0);
        }
    }
}
