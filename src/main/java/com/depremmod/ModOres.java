package com.depremmod;

import net.fabricmc.fabric.api.biome.v1.BiomeModifications;
import net.fabricmc.fabric.api.biome.v1.BiomeSelectors;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.GenerationStep;

/** Para ve para madeni. Telefon magazalarindaki saticilar para ile satis yapar. */
public final class ModOres {
	public static Item PARA;
	public static Item MADEN;
	public static Item DERIN_MADEN;

	private ModOres() {}

	private static Item ore(String name, Block copy) {
		ResourceKey<Block> blockKey = ResourceKey.create(Registries.BLOCK, DepremMod.id(name));
		ResourceKey<Item> itemKey = ResourceKey.create(Registries.ITEM, DepremMod.id(name));
		Block block = new Block(BlockBehaviour.Properties.ofFullCopy(copy).setId(blockKey));
		Item item = new BlockItem(block, new Item.Properties().setId(itemKey).useBlockDescriptionPrefix());
		Registry.register(BuiltInRegistries.BLOCK, blockKey, block);
		Registry.register(BuiltInRegistries.ITEM, itemKey, item);
		return item;
	}

	public static void initialize() {
		ResourceKey<Item> paraKey = ResourceKey.create(Registries.ITEM, DepremMod.id("para"));
		PARA = Registry.register(BuiltInRegistries.ITEM, paraKey, new Item(new Item.Properties().setId(paraKey)));
		MADEN = ore("para_madeni", Blocks.IRON_ORE);
		DERIN_MADEN = ore("derin_para_madeni", Blocks.DEEPSLATE_IRON_ORE);
		BiomeModifications.addFeature(BiomeSelectors.foundInOverworld(), GenerationStep.Decoration.UNDERGROUND_ORES,
				ResourceKey.create(Registries.PLACED_FEATURE, DepremMod.id("para_madeni")));
	}
}
