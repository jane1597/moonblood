package com.moonbound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * wolf = is a werewolf. rank 2 = true alpha (red eyes); 0/1 are derived from the pack (lone omega / pack beta).
 * alpha = uuid of the pack leader ("" = no pack; equal to your own uuid = you lead the pack).
 * blue = killed an innocent, eyes are blue until redeemed. kills = hostile kills (counted for the pack leader's climb to true alpha).
 */
public record Were(boolean wolf, int rank, boolean shifted, int kills, String alpha, boolean blue, int redeem) {
    public static final Were NONE = new Were(false, 0, false, 0, "", false, 0);

    public static final Codec<Were> CODEC = RecordCodecBuilder.create(i -> i.group(
            Codec.BOOL.optionalFieldOf("wolf", false).forGetter(Were::wolf),
            Codec.INT.optionalFieldOf("rank", 0).forGetter(Were::rank),
            Codec.BOOL.optionalFieldOf("shifted", false).forGetter(Were::shifted),
            Codec.INT.optionalFieldOf("kills", 0).forGetter(Were::kills),
            Codec.STRING.optionalFieldOf("alpha", "").forGetter(Were::alpha),
            Codec.BOOL.optionalFieldOf("blue", false).forGetter(Were::blue),
            Codec.INT.optionalFieldOf("redeem", 0).forGetter(Were::redeem)
    ).apply(i, Were::new));

    public Were withWolf(boolean v) { return new Were(v, rank, shifted, kills, alpha, blue, redeem); }
    public Were withRank(int v) { return new Were(wolf, v, shifted, kills, alpha, blue, redeem); }
    public Were withShifted(boolean v) { return new Were(wolf, rank, v, kills, alpha, blue, redeem); }
    public Were withKills(int v) { return new Were(wolf, rank, shifted, v, alpha, blue, redeem); }
    public Were withAlpha(String v) { return new Were(wolf, rank, shifted, kills, v, blue, redeem); }
    public Were withBlue(boolean v) { return new Were(wolf, rank, shifted, kills, alpha, v, 0); }
    public Were withRedeem(int v) { return new Were(wolf, rank, shifted, kills, alpha, blue, v); }

    public boolean trueAlpha() { return rank >= 2; }
    public boolean inPack() { return !alpha.isEmpty(); }
    public boolean leads(java.util.UUID self) { return alpha.equals(self.toString()); }

    /** 0 lone omega, 1 pack member or unproven leader, 2 true alpha. */
    public int power() { return trueAlpha() ? 2 : (inPack() ? 1 : 0); }

    public String title(java.util.UUID self) {
        if (trueAlpha()) return "True Alpha";
        if (leads(self)) return "Alpha (not yet proven)";
        if (inPack()) return "Beta";
        return "Omega";
    }

    public String eyes() { return blue ? "blue" : (trueAlpha() ? "red" : "gold"); }
}
