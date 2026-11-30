package com.moonbound;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class WereLogic {
    private WereLogic() {}

    public static final Map<UUID, Long> LOCK = new HashMap<>();      // wolfsbane: can't shift until this game time
    public static final Map<UUID, Long> NO_REGEN = new HashMap<>();  // silver wound: no healing until this game time
    public static final Map<UUID, Long> HOWL_CD = new HashMap<>();
    public static final Map<UUID, UUID> INVITES = new HashMap<>();   // invited player -> alpha
    public static final Set<UUID> MOON_FORCED = new HashSet<>();
    public static final Set<UUID> RAGE = new HashSet<>();

    private static final Set<String> SILVER_PATHS = Set.of(
            "silver_sword", "silver_axe", "silver_pickaxe", "silver_shovel", "silver_hoe",
            "silver_helmet", "silver_chestplate", "silver_leggings", "silver_boots");

    public static Were get(net.minecraft.world.entity.player.Player p) { return p.getData(Moonbound.WERE.get()); }
    public static void set(net.minecraft.world.entity.player.Player p, Were w) { p.setData(Moonbound.WERE.get(), w); }

    public static boolean isSilver(ItemStack s) {
        if (s.isEmpty()) return false;
        ResourceLocation id = BuiltInRegistries.ITEM.getKey(s.getItem());
        if (id.getNamespace().equals(Moonbound.ID) && SILVER_PATHS.contains(id.getPath())) return true;
        try {
            return Cfg.EXTRA_SILVER.get().contains(id.toString());
        } catch (Exception e) {
            return false;
        }
    }

    public static boolean fullMoonNight(Level l) {
        long t = l.getDayTime() % 24000L;
        return l.getMoonPhase() == 0 && t >= 13000L && t <= 23000L;
    }

    // ----------------------------------------------------------- state changes

    public static void turn(ServerPlayer p) {
        Were w = get(p);
        if (w.wolf()) return;
        set(p, new Were(true, 0, false, 0, "", false, 0));
        p.sendSystemMessage(Component.literal("You feel the change in your blood. You are an omega werewolf with gold eyes. Press V to shift, H to howl.")
                .withStyle(ChatFormatting.DARK_RED));
        p.level().playSound(null, p.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 1.5f, 0.6f);
    }

    public static void cure(ServerPlayer p) {
        Were w = get(p);
        if (!w.wolf()) return;
        set(p, Were.NONE);
        apply(p);
        p.removeEffect(MobEffects.NIGHT_VISION);
        p.sendSystemMessage(Component.literal("The curse leaves your blood. You are human again.").withStyle(ChatFormatting.GREEN));
    }

    public static void toggleShift(ServerPlayer p) {
        Were w = get(p);
        if (!w.wolf()) {
            p.displayClientMessage(Component.literal("You are not a werewolf."), true);
            return;
        }
        shift(p, !w.shifted(), false);
    }

    public static void shift(ServerPlayer p, boolean on, boolean forced) {
        Were w = get(p);
        if (!w.wolf() || w.shifted() == on) return;
        long now = p.level().getGameTime();
        if (on && !forced) {
            if (LOCK.getOrDefault(p.getUUID(), 0L) > now) {
                p.displayClientMessage(Component.literal("Wolfsbane in your blood keeps you from shifting.").withStyle(ChatFormatting.RED), true);
                return;
            }
            if (hasSilver(p)) {
                p.displayClientMessage(Component.literal("Silver burns you. You can't shift while carrying it.").withStyle(ChatFormatting.RED), true);
                return;
            }
        }
        if (!on) {
            MOON_FORCED.remove(p.getUUID());
            RAGE.remove(p.getUUID());
        }
        set(p, w.withShifted(on));
        apply(p);
        p.level().playSound(null, p.blockPosition(), on ? SoundEvents.WOLF_GROWL : SoundEvents.WOLF_WHINE, SoundSource.PLAYERS, 1.5f, on ? 0.5f : 1.0f);
        p.serverLevel().sendParticles(ParticleTypes.LARGE_SMOKE, p.getX(), p.getY() + 1, p.getZ(), 20, 0.4, 0.6, 0.4, 0.02);
        if (!on) p.removeEffect(MobEffects.NIGHT_VISION);
    }

    public static boolean hasSilver(ServerPlayer p) {
        if (isSilver(p.getMainHandItem()) || isSilver(p.getOffhandItem())) return true;
        for (EquipmentSlot s : new EquipmentSlot[]{EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
            if (isSilver(p.getItemBySlot(s))) return true;
        }
        return false;
    }

    // -------------------------------------------------------------- attributes

    private static void mod(ServerPlayer p, Holder<Attribute> attr, String id, double amount, AttributeModifier.Operation op) {
        AttributeInstance inst = p.getAttribute(attr);
        if (inst == null) return;
        ResourceLocation key = ResourceLocation.fromNamespaceAndPath(Moonbound.ID, id);
        if (Math.abs(amount) < 1.0e-9) inst.removeModifier(key);
        else inst.addOrUpdateTransientModifier(new AttributeModifier(key, amount, op));
    }

    public static void apply(ServerPlayer p) {
        Were w = get(p);
        boolean on = w.wolf() && w.shifted();
        double moon = on && fullMoonNight(p.level()) ? Cfg.MOON_MULT.get() : 1.0;
        if (on && w.blue()) moon *= Cfg.BLUE_PENALTY.get();
        int power = w.power();
        int pack = on ? packCount(p) : 0;
        var add = AttributeModifier.Operation.ADD_VALUE;
        var mulBase = AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
        mod(p, Attributes.ATTACK_DAMAGE, "dmg", on ? (Cfg.DAMAGE.get() + 1.5 * power + Cfg.PACK_DAMAGE.get() * pack) * moon : 0, add);
        mod(p, Attributes.MOVEMENT_SPEED, "speed", on ? (0.30 + 0.05 * power) * moon : 0, mulBase);
        mod(p, Attributes.MAX_HEALTH, "health", on ? (8 + 4 * power) * moon : 0, add);
        mod(p, Attributes.ARMOR, "armor", on ? 4 : 0, add);
        mod(p, Attributes.KNOCKBACK_RESISTANCE, "kb", on ? 0.4 : 0, add);
        mod(p, Attributes.STEP_HEIGHT, "step", on ? 0.5 : 0, add);
        mod(p, Attributes.JUMP_STRENGTH, "jump", on ? 0.12 : 0, add);
        mod(p, Attributes.SCALE, "scale", on ? 0.15 : 0, add);
        if (p.getHealth() > p.getMaxHealth()) p.setHealth(p.getMaxHealth());
    }

    // -------------------------------------------------------------------- pack

    public static int packCount(ServerPlayer p) {
        Were w = get(p);
        if (w.alpha().isEmpty()) return 0;
        double r = Cfg.PACK_RADIUS.get();
        int n = 0;
        for (ServerPlayer o : p.serverLevel().players()) {
            if (o == p || !o.isAlive() || o.distanceToSqr(p) > r * r) continue;
            Were ow = get(o);
            if (ow.wolf() && ow.alpha().equals(w.alpha())) n++;
        }
        return Math.min(n, 6);
    }

    public static void howl(ServerPlayer p) {
        Were w = get(p);
        if (!w.wolf()) return;
        long now = p.level().getGameTime();
        if (HOWL_CD.getOrDefault(p.getUUID(), 0L) > now) {
            p.displayClientMessage(Component.literal("You can't howl yet."), true);
            return;
        }
        HOWL_CD.put(p.getUUID(), now + Cfg.HOWL_COOLDOWN.get());
        p.level().playSound(null, p.blockPosition(), SoundEvents.WOLF_GROWL, SoundSource.PLAYERS, 3.0f, 0.4f);
        if (!w.leads(p.getUUID()) && !w.trueAlpha()) return;
        double r = Cfg.PACK_RADIUS.get();
        for (ServerPlayer o : p.serverLevel().players()) {
            if (!o.isAlive() || o.distanceToSqr(p) > r * r) continue;
            Were ow = get(o);
            if (o == p || (ow.wolf() && !w.alpha().isEmpty() && ow.alpha().equals(w.alpha()))) {
                o.addEffect(new MobEffectInstance(MobEffects.DAMAGE_BOOST, 600, 0));
                o.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 600, 0));
                o.displayClientMessage(Component.literal("The alpha's howl fills you with strength.").withStyle(ChatFormatting.GOLD), true);
            }
        }
    }

    // -------------------------------------------------------------------- eyes

    /** Two glowing eyes in front of the face: gold normally, blue after killing an innocent, red for a true alpha. */
    public static void eyes(ServerPlayer p) {
        Were w = get(p);
        if (!w.wolf() || !w.shifted()) return;
        net.minecraft.core.particles.ParticleOptions part = w.blue() ? ParticleTypes.SOUL_FIRE_FLAME
                : (w.trueAlpha() ? net.minecraft.core.particles.DustParticleOptions.REDSTONE : ParticleTypes.FLAME);
        Vec3 look = p.getLookAngle();
        Vec3 side = look.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 1.0e-4 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 c = p.getEyePosition().add(look.scale(0.3));
        for (int i = -1; i <= 1; i += 2) {
            Vec3 e = c.add(side.scale(0.11 * i));
            p.serverLevel().sendParticles(part, e.x, e.y, e.z, 1, 0, 0, 0, 0);
        }
    }

    // ------------------------------------------------------------ ash barrier

    public static void ashPush(ServerPlayer p) {
        Were w = get(p);
        if (!w.wolf()) return;
        if (!w.shifted() && !Cfg.ASH_BLOCKS_ALL_WOLVES.get()) return;
        var lvl = p.level();
        var bb = p.getBoundingBox().inflate(0.3, 0, 0.3);
        int y = (int) Math.floor(p.getY() + 0.01);
        for (int x = (int) Math.floor(bb.minX); x <= (int) Math.floor(bb.maxX); x++) {
            for (int z = (int) Math.floor(bb.minZ); z <= (int) Math.floor(bb.maxZ); z++) {
                if (!lvl.getBlockState(new BlockPos(x, y, z)).is(Moonbound.MOUNTAIN_ASH.get())) continue;
                Vec3 away = new Vec3(p.getX() - (x + 0.5), 0, p.getZ() - (z + 0.5));
                if (away.lengthSqr() < 1.0e-4) away = new Vec3(0, 0, 1);
                away = away.normalize().scale(0.45);
                p.setDeltaMovement(away.x, Math.max(p.getDeltaMovement().y, 0.05), away.z);
                p.hurtMarked = true;
                if (p.tickCount % 10 == 0) {
                    p.displayClientMessage(Component.literal("Mountain ash blocks your way.").withStyle(ChatFormatting.GRAY), true);
                }
                return;
            }
        }
    }
}
