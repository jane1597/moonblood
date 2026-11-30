package com.moonbound;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

public enum SilverTier implements Tier {
    SILVER;

    @Override public int getUses() { return 320; }
    @Override public float getSpeed() { return 6.5f; }
    @Override public float getAttackDamageBonus() { return 2.0f; }
    @Override public TagKey<Block> getIncorrectBlocksForDrops() { return BlockTags.INCORRECT_FOR_IRON_TOOL; }
    @Override public int getEnchantmentValue() { return 18; }
    @Override public Ingredient getRepairIngredient() { return Ingredient.of(Moonbound.SILVER_INGOT.get()); }
}
