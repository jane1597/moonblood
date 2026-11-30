package com.moonbound;

import java.util.List;
import net.neoforged.neoforge.common.ModConfigSpec;

public final class Cfg {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.DoubleValue BITE_CHANCE, MOON_MULT, DAMAGE, SILVER_BONUS, SILVER_TOUCH, PACK_RADIUS, PACK_DAMAGE;
    public static final ModConfigSpec.BooleanValue ALPHA_BITE_ONLY, FULL_MOON_SHIFT, RAGE_SHIFT, RITUAL, ALPHA_STEAL, ASH_BLOCKS_ALL_WOLVES;
    public static final ModConfigSpec.IntValue ALPHA_KILLS, REDEEM_KILLS, HOWL_COOLDOWN;
    public static final ModConfigSpec.BooleanValue BLUE_ON_PLAYER;
    public static final ModConfigSpec.DoubleValue BLUE_PENALTY;
    public static final ModConfigSpec.ConfigValue<List<? extends String>> EXTRA_SILVER;

    static {
        ModConfigSpec.Builder b = new ModConfigSpec.Builder();
        b.push("werewolf");
        BITE_CHANCE = b.comment("Chance a shifted werewolf's hit on another player turns them.").defineInRange("biteChance", 0.35, 0.0, 1.0);
        ALPHA_BITE_ONLY = b.comment("Only alphas can turn people.").define("onlyAlphasBite", false);
        RITUAL = b.comment("Allow the craftable Moon Blood drink to turn you.").define("allowMoonBlood", true);
        DAMAGE = b.comment("Base bonus attack damage in wolf form (omega). Beta/alpha add more.").defineInRange("wolfDamage", 4.0, 0.0, 100.0);
        MOON_MULT = b.comment("Wolf-form bonuses are multiplied by this on a full-moon night.").defineInRange("fullMoonMultiplier", 1.5, 1.0, 10.0);
        FULL_MOON_SHIFT = b.comment("Werewolves are forced into wolf form on full-moon nights.").define("fullMoonForcesShift", true);
        RAGE_SHIFT = b.comment("Werewolves shift on their own when badly hurt.").define("rageShift", true);
        ALPHA_KILLS = b.comment("Hostile mobs a pack leader must kill (after founding the pack) to become a true alpha with red eyes.").defineInRange("hostileKillsToTrueAlpha", 150, 1, 100000);
        REDEEM_KILLS = b.comment("Hostile kills needed to clear blue eyes.").defineInRange("hostileKillsToClearBlueEyes", 25, 1, 100000);
        BLUE_ON_PLAYER = b.comment("Killing a non-werewolf player also turns the eyes blue.").define("blueEyesOnPlayerKill", true);
        BLUE_PENALTY = b.comment("Wolf-form bonuses are multiplied by this while the eyes are blue (guilt).").defineInRange("blueEyesStrength", 0.8, 0.0, 1.0);
        ALPHA_STEAL = b.comment("A werewolf that kills an alpha werewolf takes the alpha rank.").define("killAlphaToTakeRank", true);
        b.pop();
        b.push("silver");
        SILVER_BONUS = b.comment("Extra damage silver weapons do to werewolves.").defineInRange("silverBonusDamage", 5.0, 0.0, 100.0);
        SILVER_TOUCH = b.comment("Damage per 2 seconds a werewolf takes while holding or wearing silver (0 = off).").defineInRange("silverTouchDamage", 1.0, 0.0, 20.0);
        EXTRA_SILVER = b.comment("Other item ids that count as silver, e.g. [\"somemod:silver_sword\"].")
                .defineListAllowEmpty("extraSilverItems", List.of(), () -> "", o -> o instanceof String);
        b.pop();
        b.push("pack");
        PACK_RADIUS = b.defineInRange("packRadius", 32.0, 1.0, 256.0);
        PACK_DAMAGE = b.comment("Bonus damage per nearby pack member (max 6 members count).").defineInRange("damagePerPackMember", 0.5, 0.0, 20.0);
        HOWL_COOLDOWN = b.comment("Ticks between howls.").defineInRange("howlCooldownTicks", 1200, 20, 1000000);
        b.pop();
        b.push("mountainAsh");
        ASH_BLOCKS_ALL_WOLVES = b.comment("Mountain ash stops werewolves in both forms (false = only in wolf form).").define("blocksHumanFormToo", true);
        b.pop();
        SPEC = b.build();
    }

    private Cfg() {}
}
