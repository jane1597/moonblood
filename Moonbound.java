package com.moonbound;

import java.util.EnumMap;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

@Mod(Moonbound.ID)
public class Moonbound {
    public static final String ID = "moonbound";

    public static final DeferredRegister<AttachmentType<?>> ATTACH = DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, ID);
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<ArmorMaterial> ARMOR_MATERIALS = DeferredRegister.create(Registries.ARMOR_MATERIAL, ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);

    public static final DeferredHolder<AttachmentType<?>, AttachmentType<Were>> WERE = ATTACH.register("were",
            () -> AttachmentType.builder(() -> Were.NONE).serialize(Were.CODEC).copyOnDeath().build());

    // ---- blocks
    public static final DeferredBlock<Block> SILVER_ORE = BLOCKS.registerBlock("silver_ore", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE));
    public static final DeferredBlock<Block> DEEPSLATE_SILVER_ORE = BLOCKS.registerBlock("deepslate_silver_ore", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE_IRON_ORE));
    public static final DeferredBlock<Block> RAW_SILVER_BLOCK = BLOCKS.registerBlock("raw_silver_block", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK));
    public static final DeferredBlock<Block> SILVER_BLOCK = BLOCKS.registerBlock("silver_block", Block::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK));
    public static final DeferredBlock<MountainAshBlock> MOUNTAIN_ASH = BLOCKS.registerBlock("mountain_ash", MountainAshBlock::new,
            BlockBehaviour.Properties.of().noCollission().noOcclusion().instabreak().sound(SoundType.WOOL).pushReaction(PushReaction.DESTROY));

    // ---- block items
    public static final DeferredItem<BlockItem> SILVER_ORE_ITEM = ITEMS.registerSimpleBlockItem(SILVER_ORE);
    public static final DeferredItem<BlockItem> DEEPSLATE_SILVER_ORE_ITEM = ITEMS.registerSimpleBlockItem(DEEPSLATE_SILVER_ORE);
    public static final DeferredItem<BlockItem> RAW_SILVER_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(RAW_SILVER_BLOCK);
    public static final DeferredItem<BlockItem> SILVER_BLOCK_ITEM = ITEMS.registerSimpleBlockItem(SILVER_BLOCK);
    public static final DeferredItem<BlockItem> MOUNTAIN_ASH_ITEM = ITEMS.registerSimpleBlockItem(MOUNTAIN_ASH);

    // ---- materials
    public static final DeferredItem<Item> RAW_SILVER = ITEMS.registerSimpleItem("raw_silver");
    public static final DeferredItem<Item> SILVER_INGOT = ITEMS.registerSimpleItem("silver_ingot");
    public static final DeferredItem<Item> WOLFSBANE = ITEMS.registerSimpleItem("wolfsbane",
            new Item.Properties().food(new FoodProperties.Builder().nutrition(1).saturationModifier(0.1f).alwaysEdible().build()));
    public static final DeferredItem<Item> MOON_BLOOD = ITEMS.register("moon_blood",
            () -> new TonicItem(new Item.Properties().stacksTo(1), false));
    public static final DeferredItem<Item> WOLFSBANE_TONIC = ITEMS.register("wolfsbane_tonic",
            () -> new TonicItem(new Item.Properties().stacksTo(1), true));

    // ---- silver gear
    public static final DeferredItem<Item> SILVER_SWORD = ITEMS.register("silver_sword",
            () -> new SwordItem(SilverTier.SILVER, new Item.Properties().attributes(SwordItem.createAttributes(SilverTier.SILVER, 3, -2.4f))));
    public static final DeferredItem<Item> SILVER_PICKAXE = ITEMS.register("silver_pickaxe",
            () -> new PickaxeItem(SilverTier.SILVER, new Item.Properties().attributes(PickaxeItem.createAttributes(SilverTier.SILVER, 1.0f, -2.8f))));
    public static final DeferredItem<Item> SILVER_AXE = ITEMS.register("silver_axe",
            () -> new AxeItem(SilverTier.SILVER, new Item.Properties().attributes(AxeItem.createAttributes(SilverTier.SILVER, 6.0f, -3.1f))));
    public static final DeferredItem<Item> SILVER_SHOVEL = ITEMS.register("silver_shovel",
            () -> new ShovelItem(SilverTier.SILVER, new Item.Properties().attributes(ShovelItem.createAttributes(SilverTier.SILVER, 1.5f, -3.0f))));
    public static final DeferredItem<Item> SILVER_HOE = ITEMS.register("silver_hoe",
            () -> new HoeItem(SilverTier.SILVER, new Item.Properties().attributes(HoeItem.createAttributes(SilverTier.SILVER, -2.0f, -1.0f))));

    public static final DeferredHolder<ArmorMaterial, ArmorMaterial> SILVER_ARMOR = ARMOR_MATERIALS.register("silver",
            () -> new ArmorMaterial(
                    Util.make(new EnumMap<>(ArmorItem.Type.class), m -> {
                        m.put(ArmorItem.Type.BOOTS, 2);
                        m.put(ArmorItem.Type.LEGGINGS, 5);
                        m.put(ArmorItem.Type.CHESTPLATE, 6);
                        m.put(ArmorItem.Type.HELMET, 2);
                        m.put(ArmorItem.Type.BODY, 5);
                    }),
                    18,
                    SoundEvents.ARMOR_EQUIP_IRON,
                    () -> Ingredient.of(SILVER_INGOT.get()),
                    List.of(new ArmorMaterial.Layer(ResourceLocation.fromNamespaceAndPath(ID, "silver"))),
                    0.5f,
                    0.0f));

    public static final DeferredItem<Item> SILVER_HELMET = ITEMS.register("silver_helmet",
            () -> new ArmorItem(SILVER_ARMOR, ArmorItem.Type.HELMET, new Item.Properties().durability(ArmorItem.Type.HELMET.getDurability(22))));
    public static final DeferredItem<Item> SILVER_CHESTPLATE = ITEMS.register("silver_chestplate",
            () -> new ArmorItem(SILVER_ARMOR, ArmorItem.Type.CHESTPLATE, new Item.Properties().durability(ArmorItem.Type.CHESTPLATE.getDurability(22))));
    public static final DeferredItem<Item> SILVER_LEGGINGS = ITEMS.register("silver_leggings",
            () -> new ArmorItem(SILVER_ARMOR, ArmorItem.Type.LEGGINGS, new Item.Properties().durability(ArmorItem.Type.LEGGINGS.getDurability(22))));
    public static final DeferredItem<Item> SILVER_BOOTS = ITEMS.register("silver_boots",
            () -> new ArmorItem(SILVER_ARMOR, ArmorItem.Type.BOOTS, new Item.Properties().durability(ArmorItem.Type.BOOTS.getDurability(22))));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.moonbound"))
                    .icon(() -> new ItemStack(SILVER_SWORD.get()))
                    .displayItems((params, out) -> ITEMS.getEntries().forEach(h -> out.accept(h.get())))
                    .build());

    public Moonbound(IEventBus bus, ModContainer container) {
        ATTACH.register(bus);
        BLOCKS.register(bus);
        ITEMS.register(bus);
        ARMOR_MATERIALS.register(bus);
        TABS.register(bus);
        bus.addListener(Net::register);
        container.registerConfig(ModConfig.Type.COMMON, Cfg.SPEC);
        NeoForge.EVENT_BUS.register(Events.class);
    }
}
