package dev.nagi.carpet;

import carpet.settings.ParsedRule;
import carpet.settings.Rule;
import carpet.settings.RuleCategory;
import carpet.settings.Validator;
import carpet.utils.Translations;
import net.minecraft.commands.CommandSourceStack;

public final class NagiSettings {
    public static final String NAGI = "Nagi";
    public static final double MIN_POSITIVE_DROP_PRECISION = 1.0E-16;
    public static final double MAX_DROP_PRECISION = 1.0;

    @Rule(
            desc = "Ender pearls thrown by players will conditionally load their current or nearby chunks.",
            extra = {
                    "Backported and modified from the vanilla 1.21.2+ ender pearl chunk loading mechanism.",
                    "Note: Pearls with y<258 or next-tick y<258 will load terrain; if they fly through unexplored chunks, this can significantly increase world save size.",
                    "When using this rule, please disable Carpet Extra's enderPearlChunkLoading and remove the PearlTickets mod."
            },
            category = {RuleCategory.FEATURE, NAGI}
    )
    public static boolean nEnderPearlChunkLoading = false;

    static long dropRevision;

    @Rule(
            desc = "When an ender pearl's X and Z coordinates remain unchanged while its Y coordinate continuously decreases for a set duration, boosts its falling speed to 4000 blocks/s, restoring vanilla falling when 258<=y<458.",
            extra = {
                    "Disabled when set to 0 (default), enabled with a positive integer, unit: gt. X/Z tolerance is controlled by nEnderPearlDropPrecision (default 0.0001, measured from the timing start position), Y: full precision.",
                    "Restores vanilla falling mechanics when a collidable entity is detected during high-speed descent."
            },
            category = {RuleCategory.FEATURE, RuleCategory.EXPERIMENTAL, NAGI},
            options = {"0", "400", "800"},
            strict = false,
            validate = Validator.NONNEGATIVE_NUMBER.class
    )
    public static int nEnderPearlDropUnlimitedSpeed = 0;

    @Rule(
            desc = "Sets the maximum allowed horizontal X/Z offset (relative to the timing start position) for nEnderPearlDropUnlimitedSpeed to treat a pearl's X/Z coordinates as unchanged.",
            extra = {
                    "0 means full precision (exact double equality); otherwise valid range is 1e-16 to 1.0 (default 0.0001; positive values smaller than 1e-16 are rejected).",
                    "Changing this rule resets active pearl drop timers; only takes effect together with nEnderPearlDropUnlimitedSpeed."
            },
            category = {RuleCategory.FEATURE, RuleCategory.EXPERIMENTAL, NAGI},
            options = {"0", "0.00001", "0.0001", "0.001", "0.01", "1"},
            strict = false,
            validate = DropPrecisionValidator.class
    )
    public static double nEnderPearlDropPrecision = 0.0001;

    public static boolean isValidDropPrecision(double value, String rawInput) {
        if (rawInput != null && rawInput.trim().startsWith("-")) {
            return false;
        }
        if (!Double.isFinite(value)) {
            return false;
        }
        return value == 0.0 || (value >= MIN_POSITIVE_DROP_PRECISION && value <= MAX_DROP_PRECISION);
    }

    public static final class DropPrecisionValidator extends Validator<Double> {
        @Override
        public Double validate(CommandSourceStack source, ParsedRule<Double> currentRule, Double newValue, String string) {
            if (newValue == null || !isValidDropPrecision(newValue, string)) {
                return null;
            }
            return newValue == 0.0 ? 0.0 : newValue;
        }

        @Override
        public String description() {
            return Translations.tr(
                    "nagi.error.drop_precision_invalid",
                    "nEnderPearlDropPrecision must be 0 (full precision) or a number from 1e-16 to 1.0.");
        }
    }

    private NagiSettings() {
    }
}
