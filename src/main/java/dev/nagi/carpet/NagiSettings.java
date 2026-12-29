package dev.nagi.carpet;

import carpet.settings.Rule;
import carpet.settings.RuleCategory;
import carpet.settings.Validator;

public final class NagiSettings {
    public static final String NAGI = "Nagi";

    @Rule(
            desc = "Ender pearls thrown by players will conditionally load their current or nearby chunks.",
            extra = {
                    "Backported and modified from the vanilla 1.21.2+ ender pearl chunk loading mechanism.",
                    "Note: Pearls with y<258 or next-tick y<258 will load terrain; if they fly through unexplored chunks, this can significantly increase world save size.",
                    "When using this rule, please disable Carpet Extra's enderPearlChunkLoading and remove the PearlTickets mod."
            },
            category = {RuleCategory.FEATURE, NAGI}
    )
    public static boolean NEnderPearlChunkLoading = false;

    static long dropRevision;

    @Rule(
            desc = "When an ender pearl's X and Z coordinates remain unchanged while its Y coordinate continuously decreases for a set duration, boosts its falling speed to 4000 blocks/s, restoring vanilla falling when 258<=y<458.",
            extra = {
                    "Disabled when set to 0 (default), enabled with a positive integer, unit: gt. Coordinate precision: X/Z rounded to 0.0001, Y full precision.",
                    "Restores vanilla falling mechanics when a collidable entity is detected during high-speed descent."
            },
            category = {RuleCategory.FEATURE, NAGI},
            options = {"0", "400", "800"},
            strict = false,
            validate = Validator.NONNEGATIVE_NUMBER.class
    )
    public static int NDropUnlimitedSpeed = 0;

    private NagiSettings() {
    }
}
