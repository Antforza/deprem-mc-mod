package com.depremmod;

import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;

/** Celik blok: etrafindaki yapiyi depremde yikilmaktan korur. */
public final class ModBlocks {
	public static final ResourceKey<Block> CELIK_KEY =
			ResourceKey.create(Registries.BLOCK, DepremMod.id("celik_blok"));
	public static final ResourceKey<Item> CELIK_ITEM_KEY =
			ResourceKey.create(Registries.ITEM, DepremMod.id("celik_blok"));

	public static final Block CELIK_BLOK =
			new Block(BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).setId(CELIK_KEY));
	public static final Item CELIK_ITEM =
			new BlockItem(CELIK_BLOK, new Item.Properties().setId(CELIK_ITEM_KEY).useBlockDescriptionPrefix());

	private ModBlocks() {}

	public static void initialize() {
		Registry.register(BuiltInRegistries.BLOCK, CELIK_KEY, CELIK_BLOK);
		Registry.register(BuiltInRegistries.ITEM, CELIK_ITEM_KEY, CELIK_ITEM);
		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(tab -> tab.accept(CELIK_ITEM));
	}
}
