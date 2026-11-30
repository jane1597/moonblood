package com.moonbound;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;

/** A drinkable bottle: Moon Blood turns you into a werewolf, the Wolfsbane Tonic cures you. */
public class TonicItem extends Item {
    private final boolean cure;

    public TonicItem(Properties props, boolean cure) {
        super(props);
        this.cure = cure;
    }

    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.DRINK; }

    // Both signatures on purpose: whichever one this Minecraft version uses will be picked up.
    public int getUseDuration(ItemStack stack) { return 32; }
    public int getUseDuration(ItemStack stack, LivingEntity entity) { return 32; }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return ItemUtils.startUsingInstantly(level, player, hand);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (entity instanceof ServerPlayer p) {
            if (cure) WereLogic.cure(p); else if (Cfg.RITUAL.get()) WereLogic.turn(p);
        }
        if (entity instanceof Player pl) {
            if (pl.getAbilities().instabuild) return stack;
            stack.shrink(1);
            ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
            if (stack.isEmpty()) return bottle;
            if (!pl.getInventory().add(bottle)) pl.drop(bottle, false);
        }
        return stack;
    }
}
