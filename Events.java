package com.moonbound;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import java.util.List;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.WaterAnimal;
import net.minecraft.world.entity.npc.AbstractVillager;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class Events {
    private Events() {}

    public static final TagKey<EntityType<?>> WEREWOLVES =
            TagKey.create(Registries.ENTITY_TYPE, ResourceLocation.fromNamespaceAndPath(Moonbound.ID, "werewolves"));

    private static boolean isWerewolf(LivingEntity e) {
        if (e instanceof Player p) return WereLogic.get(p).wolf();
        return e.getType().is(WEREWOLVES);
    }

    // ------------------------------------------------------------------- tick

    @SubscribeEvent
    public static void tick(PlayerTickEvent.Post e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        Were w = WereLogic.get(p);
        if (!w.wolf()) return;
        WereLogic.ashPush(p);
        if (p.tickCount % 10 == 0) WereLogic.eyes(p);
        if (p.tickCount % 20 != 5) return;

        long now = p.level().getGameTime();
        UUID id = p.getUUID();
        boolean moonNight = WereLogic.fullMoonNight(p.level());

        if (Cfg.FULL_MOON_SHIFT.get()) {
            if (moonNight && !w.shifted()) {
                WereLogic.shift(p, true, true);
                WereLogic.MOON_FORCED.add(id);
                p.displayClientMessage(Component.literal("The full moon takes you.").withStyle(ChatFormatting.DARK_RED), true);
            } else if (!moonNight && WereLogic.MOON_FORCED.contains(id)) {
                WereLogic.MOON_FORCED.remove(id);
                WereLogic.shift(p, false, true);
            }
        }
        w = WereLogic.get(p);
        if (Cfg.RAGE_SHIFT.get()) {
            if (!w.shifted() && p.getHealth() < p.getMaxHealth() * 0.25f && WereLogic.LOCK.getOrDefault(id, 0L) <= now && !WereLogic.hasSilver(p)) {
                WereLogic.shift(p, true, true);
                WereLogic.RAGE.add(id);
            } else if (w.shifted() && WereLogic.RAGE.contains(id) && p.getHealth() >= p.getMaxHealth() * 0.9f) {
                WereLogic.RAGE.remove(id);
                WereLogic.shift(p, false, true);
            }
        }
        w = WereLogic.get(p);

        if (Cfg.SILVER_TOUCH.get() > 0 && p.tickCount % 40 == 5 && WereLogic.hasSilver(p)) {
            p.hurt(p.damageSources().magic(), Cfg.SILVER_TOUCH.get().floatValue());
            WereLogic.NO_REGEN.put(id, now + 100);
        }

        WereLogic.apply(p);
        if (w.shifted()) {
            p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
            if (WereLogic.NO_REGEN.getOrDefault(id, 0L) <= now && p.getHealth() < p.getMaxHealth()) {
                p.heal(1.0f + w.power() * 0.5f);
            }
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        UUID id = e.getEntity().getUUID();
        WereLogic.MOON_FORCED.remove(id);
        WereLogic.RAGE.remove(id);
        WereLogic.INVITES.remove(id);
    }

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) WereLogic.apply(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Were w = WereLogic.get(p);
            if (w.shifted()) WereLogic.set(p, w.withShifted(false));
            WereLogic.apply(p);
        }
    }

    // ----------------------------------------------------------------- combat

    @SubscribeEvent
    public static void incoming(LivingIncomingDamageEvent e) {
        LivingEntity victim = e.getEntity();
        if (!isWerewolf(victim)) return;
        DamageSource src = e.getSource();
        if (src.getEntity() instanceof LivingEntity attacker && src.getDirectEntity() == attacker
                && WereLogic.isSilver(attacker.getMainHandItem())) {
            e.setAmount(e.getAmount() + Cfg.SILVER_BONUS.get().floatValue());
            WereLogic.NO_REGEN.put(victim.getUUID(), victim.level().getGameTime() + 200);
        }
    }

    @SubscribeEvent
    public static void damaged(LivingDamageEvent.Post e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer a)) return;
        if (e.getSource().getDirectEntity() != a) return;
        Were aw = WereLogic.get(a);
        if (!aw.wolf() || !aw.shifted()) return;
        if (!(e.getEntity() instanceof ServerPlayer v) || WereLogic.get(v).wolf()) return;
        if (Cfg.ALPHA_BITE_ONLY.get() && !aw.trueAlpha() && !aw.leads(a.getUUID())) return;
        if (a.getRandom().nextDouble() < Cfg.BITE_CHANCE.get()) {
            WereLogic.turn(v);
            a.displayClientMessage(Component.literal("You bit " + v.getName().getString() + ". They will turn.").withStyle(ChatFormatting.DARK_RED), true);
        }
    }

    @SubscribeEvent
    public static void kill(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer k)) return;
        Were w = WereLogic.get(k);
        if (!w.wolf() || !w.shifted()) return;
        LivingEntity v = e.getEntity();
        boolean hostile = v instanceof Monster;
        boolean innocent = v instanceof Animal || v instanceof AbstractVillager || v instanceof WaterAnimal
                || (v instanceof Player vp0 && !WereLogic.get(vp0).wolf() && Cfg.BLUE_ON_PLAYER.get());
        boolean changed = false;

        if (innocent && !w.blue()) {
            w = w.withBlue(true);
            k.sendSystemMessage(Component.literal("You killed an innocent. Your eyes turn blue.").withStyle(ChatFormatting.BLUE));
            changed = true;
        } else if (hostile) {
            if (w.blue()) {
                w = w.withRedeem(w.redeem() + 1);
                if (w.redeem() >= Cfg.REDEEM_KILLS.get()) {
                    w = w.withBlue(false);
                    k.sendSystemMessage(Component.literal("Your eyes are " + w.eyes() + " again.").withStyle(ChatFormatting.GOLD));
                }
            }
            if (w.leads(k.getUUID()) && !w.trueAlpha()) {
                w = w.withKills(w.kills() + 1);
                if (w.kills() >= Cfg.ALPHA_KILLS.get()) {
                    w = w.withRank(2);
                    k.sendSystemMessage(Component.literal("You have proven yourself. You are a true alpha, your eyes burn red.").withStyle(ChatFormatting.RED));
                }
            }
            changed = true;
        }

        if (Cfg.ALPHA_STEAL.get() && v instanceof ServerPlayer vp) {
            Were vw = WereLogic.get(vp);
            if (vw.wolf() && vw.trueAlpha() && !w.trueAlpha()) {
                WereLogic.set(vp, vw.withRank(0));
                w = w.withRank(2);
                k.sendSystemMessage(Component.literal("You took the alpha's power.").withStyle(ChatFormatting.RED));
            }
        }
        if (changed || w.trueAlpha()) {
            WereLogic.set(k, w);
            WereLogic.apply(k);
        }
    }

    @SubscribeEvent
    public static void ate(LivingEntityUseItemEvent.Finish e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || !e.getItem().is(Moonbound.WOLFSBANE.get())) return;
        Were w = WereLogic.get(p);
        if (!w.wolf()) return;
        p.addEffect(new MobEffectInstance(MobEffects.POISON, 200, 0));
        p.addEffect(new MobEffectInstance(MobEffects.WEAKNESS, 1200, 1));
        p.addEffect(new MobEffectInstance(MobEffects.CONFUSION, 200, 0));
        WereLogic.LOCK.put(p.getUUID(), p.level().getGameTime() + 3600);
        WereLogic.NO_REGEN.put(p.getUUID(), p.level().getGameTime() + 600);
        if (w.shifted()) WereLogic.shift(p, false, true);
        p.displayClientMessage(Component.literal("Wolfsbane burns through your blood.").withStyle(ChatFormatting.RED), true);
    }

    // --------------------------------------------------------------- commands

    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("wolf")
                .then(Commands.literal("shift").executes(c -> { WereLogic.toggleShift(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("howl").executes(c -> { WereLogic.howl(c.getSource().getPlayerOrException()); return 1; }))
                .then(Commands.literal("status").executes(c -> status(c.getSource())))
                .then(Commands.literal("pack")
                        .then(Commands.literal("invite").then(Commands.argument("player", EntityArgument.player()).executes(c ->
                                invite(c.getSource(), EntityArgument.getPlayer(c, "player")))))
                        .then(Commands.literal("create").executes(c -> create(c.getSource())))
                        .then(Commands.literal("accept").executes(c -> accept(c.getSource())))
                        .then(Commands.literal("leave").executes(c -> leave(c.getSource())))
                        .then(Commands.literal("list").executes(c -> list(c.getSource()))))
                .then(Commands.literal("admin").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("turn").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            WereLogic.turn(EntityArgument.getPlayer(c, "player")); return 1; })))
                        .then(Commands.literal("cure").then(Commands.argument("player", EntityArgument.player()).executes(c -> {
                            WereLogic.cure(EntityArgument.getPlayer(c, "player")); return 1; })))
                        .then(Commands.literal("rank").then(Commands.argument("player", EntityArgument.player())
                                .then(Commands.argument("rank", IntegerArgumentType.integer(0, 2)).executes(c -> {
                                    ServerPlayer t = EntityArgument.getPlayer(c, "player");
                                    WereLogic.set(t, WereLogic.get(t).withRank(IntegerArgumentType.getInteger(c, "rank") >= 2 ? 2 : 0));
                                    WereLogic.apply(t);
                                    return 1;
                                }))))));
    }

    private static int status(CommandSourceStack s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        Were w = WereLogic.get(p);
        String text = !w.wolf() ? "You are human."
                : w.title(p.getUUID()) + ", " + w.eyes() + " eyes, " + (w.shifted() ? "shifted" : "human form")
                + (w.leads(p.getUUID()) && !w.trueAlpha() ? ", " + w.kills() + "/" + Cfg.ALPHA_KILLS.get() + " hostile kills to true alpha" : "")
                + (w.blue() ? ", " + w.redeem() + "/" + Cfg.REDEEM_KILLS.get() + " kills to clear blue eyes" : "");
        s.sendSuccess(() -> Component.literal(text).withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int invite(CommandSourceStack s, ServerPlayer target) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        Were w = WereLogic.get(p);
        if (!w.wolf() || !w.leads(p.getUUID())) { s.sendFailure(Component.literal("Only a pack leader can invite. Make a pack with /wolf pack create.")); return 0; }
        Were tw = WereLogic.get(target);
        if (!tw.wolf()) { s.sendFailure(Component.literal("They are not a werewolf.")); return 0; }
        WereLogic.INVITES.put(target.getUUID(), p.getUUID());
        target.sendSystemMessage(Component.literal(p.getName().getString() + " invites you to their pack. Type /wolf pack accept.").withStyle(ChatFormatting.GOLD));
        s.sendSuccess(() -> Component.literal("Invite sent."), false);
        return 1;
    }

    private static int create(CommandSourceStack s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        Were w = WereLogic.get(p);
        if (!w.wolf()) { s.sendFailure(Component.literal("You are not a werewolf.")); return 0; }
        if (w.inPack()) { s.sendFailure(Component.literal("You are already in a pack. Leave it first.")); return 0; }
        WereLogic.set(p, w.withAlpha(p.getUUID().toString()).withKills(0));
        WereLogic.apply(p);
        s.sendSuccess(() -> Component.literal("You started a pack. Kill " + Cfg.ALPHA_KILLS.get() + " hostile mobs in wolf form to become a true alpha.").withStyle(ChatFormatting.GOLD), false);
        return 1;
    }

    private static int accept(CommandSourceStack s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        UUID alpha = WereLogic.INVITES.remove(p.getUUID());
        if (alpha == null) { s.sendFailure(Component.literal("No pending invite.")); return 0; }
        ServerPlayer a = s.getServer().getPlayerList().getPlayer(alpha);
        if (a == null) { s.sendFailure(Component.literal("That alpha is offline.")); return 0; }
        if (WereLogic.get(p).inPack()) { s.sendFailure(Component.literal("Leave your pack first.")); return 0; }
        WereLogic.set(p, WereLogic.get(p).withAlpha(alpha.toString()));
        WereLogic.apply(p);
        s.sendSuccess(() -> Component.literal("You joined " + a.getName().getString() + "'s pack.").withStyle(ChatFormatting.GREEN), false);
        return 1;
    }

    private static int leave(CommandSourceStack s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        WereLogic.set(p, WereLogic.get(p).withAlpha(""));
        s.sendSuccess(() -> Component.literal("You left your pack."), false);
        return 1;
    }

    private static int list(CommandSourceStack s) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        ServerPlayer p = s.getPlayerOrException();
        Were w = WereLogic.get(p);
        if (w.alpha().isEmpty()) { s.sendFailure(Component.literal("You have no pack.")); return 0; }
        StringBuilder sb = new StringBuilder("Pack: ");
        List<ServerPlayer> all = s.getServer().getPlayerList().getPlayers();
        for (ServerPlayer o : all) {
            Were ow = WereLogic.get(o);
            if (ow.wolf() && ow.alpha().equals(w.alpha())) sb.append(o.getName().getString()).append(" (").append(ow.title(o.getUUID())).append(") ");
        }
        s.sendSuccess(() -> Component.literal(sb.toString()).withStyle(ChatFormatting.AQUA), false);
        return 1;
    }
}
