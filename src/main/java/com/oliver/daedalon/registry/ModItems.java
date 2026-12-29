package com.oliver.daedalon.registry;

import com.oliver.daedalon.block.LouterionBasinBlock;
import com.oliver.daedalon.item.DecorBlockItem;
import com.oliver.daedalon.item.LouterionBasinItem;
import com.oliver.daedalon.item.OlympianGodItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.resources.Identifier;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModItems {
    private static final List<Item> BY_BLOCK = new ArrayList<>();
    private static final List<Item> CATALOGUE_ITEMS = new ArrayList<>();
    private static final List<Item> OLYMPIAN_GOD_ITEMS = new ArrayList<>();
    private static boolean selectorsRegistered;

    public static final Item EMBLEM = Registry.register(
            BuiltInRegistries.ITEM,
            Identifier.fromNamespaceAndPath(ModBlocks.MOD_ID, "emblem"),
            new Item(new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, Identifier.fromNamespaceAndPath(ModBlocks.MOD_ID, "emblem")))) {
                @Override
                public void appendHoverText(ItemStack stack, Item.TooltipContext context, net.minecraft.world.item.component.TooltipDisplay display, java.util.function.Consumer<Component> tooltip, TooltipFlag type) {
                    tooltip.accept(Component.translatable("tooltip.daedalon.emblem").withStyle(ChatFormatting.GRAY));
                }
            }
    );

    private ModItems() {
    }

    static Item registerBlockItem(Identifier id, Block block) {
        Item.Properties properties = new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id)).useBlockDescriptionPrefix();
        return registerBlockItem(id, block instanceof LouterionBasinBlock basin
                ? new LouterionBasinItem(basin, properties) : new DecorBlockItem(block, properties));
    }

    /** Shared registration for block items with their own interaction or tooltip. */
    public static BlockItem registerBlockItem(Identifier id, BlockItem item) {
        Registry.register(BuiltInRegistries.ITEM, id, item);
        BY_BLOCK.add(item);
        CATALOGUE_ITEMS.add(item);
        return item;
    }

    public static List<Item> blockItems() {
        return Collections.unmodifiableList(BY_BLOCK);
    }

    /** Block items plus placement selectors, in their registration order. */
    public static List<Item> catalogueItems() {
        return Collections.unmodifiableList(CATALOGUE_ITEMS);
    }

    public static List<ItemStack> catalogueStacks(Item item) {
        ItemStack normal = item.getDefaultInstance();
        return item instanceof LouterionBasinItem basin ? List.of(normal, basin.largeStack()) : List.of(normal);
    }

    public static List<Item> olympianGodItems() {
        return Collections.unmodifiableList(OLYMPIAN_GOD_ITEMS);
    }

    public static void register() {
        if (selectorsRegistered) return;
        // All statue block items exist now; each selector caches its twelve
        // actual targets once instead of looking them up during placement.
        for (DecorMaterial material : DecorMaterial.values()) {
            registerOlympianGod(material.id());
            registerOlympianGod(material.id() + "_aged");
        }
        for (DecorMetal metal : DecorMetal.values()) registerOlympianGod(metal.id());
        selectorsRegistered = true;
    }

    private static void registerOlympianGod(String materialPrefix) {
        Identifier id = Identifier.fromNamespaceAndPath(ModBlocks.MOD_ID, materialPrefix + "_" + OlympianGodItem.ID_SUFFIX);
        Item item = Registry.register(BuiltInRegistries.ITEM, id, new OlympianGodItem(new Item.Properties().setId(net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.ITEM, id)), materialPrefix));
        OLYMPIAN_GOD_ITEMS.add(item);
        CATALOGUE_ITEMS.add(item);
    }
}
