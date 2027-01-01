package com.depremmod;

import com.depremmod.client.PhoneModels;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.component.ItemLore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.List;
import java.util.function.Function;

public final class ModItems {
	public static final ResourceKey<Item> TELEFON_KEY =
			ResourceKey.create(Registries.ITEM, DepremMod.id("telefon"));

	public static final Item TELEFON = register(TELEFON_KEY, TelefonItem::new, new Item.Properties().stacksTo(1));

	public static final Item GUCLENDIRICI = register(
			ResourceKey.create(Registries.ITEM, DepremMod.id("guclendirici")),
			GuclendiriciItem::new, new Item.Properties().stacksTo(1).rarity(Rarity.EPIC));

	/** Her model ve renk ayri bir esya (deprem:iphone_17_pro_max_turuncu gibi). */
	public static final List<Item> PHONES = new ArrayList<>();

	static {
		for (PhoneModels.Variant v : PhoneModels.VARIANTS) {
			PHONES.add(register(ResourceKey.create(Registries.ITEM, DepremMod.id(v.id())),
					p -> new TelefonItem(p, v), new Item.Properties().stacksTo(1)));
		}
	}

	/** "model|cesit" -> kilif esyasi. */
	public static final Map<String, Item> CASE_ITEMS = new LinkedHashMap<>();

	static {
		for (PhoneModels.Model m : PhoneModels.ALL) {
			for (int i = 0; i < PhoneModels.CASES.length; i++) {
				String model = m.name();
				int style = i;
				String id = "kilif_" + PhoneModels.slug(model) + "_" + PhoneModels.CASES[i][0];
				CASE_ITEMS.put(model + "|" + i, register(ResourceKey.create(Registries.ITEM, DepremMod.id(id)),
						p -> new KilifItem(p, model, style), new Item.Properties().stacksTo(1)
								// Aramada "redmi note kilif" yazinca bulunsun
								.component(DataComponents.LORE, new ItemLore(List.of(Component.literal(series(model) + " kılıf"))))));
			}
		}
	}

	private static String series(String model) {
		for (String s : new String[] {"Redmi Note", "Redmi", "iPhone", "Galaxy Z Flip", "Galaxy Z", "Galaxy Note", "Galaxy A", "Galaxy", "Nokia"}) {
			if (model.startsWith(s)) {
				return s.equals("Galaxy Z") ? "Galaxy Z Fold" : s.equals("Galaxy") ? "Galaxy S" : s;
			}
		}
		return model;
	}

	private ModItems() {}

	private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties props) {
		Item item = factory.apply(props.setId(key));
		Registry.register(BuiltInRegistries.ITEM, key, item);
		return item;
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, DepremMod.id("kiliflar"),
				FabricCreativeModeTab.builder()
						.title(Component.literal("Kılıflar"))
						.icon(() -> new ItemStack(CASE_ITEMS.values().iterator().next()))
						.displayItems((params, output) -> {
							for (Item kilif : CASE_ITEMS.values()) {
								output.accept(kilif);
							}
						})
						.build());

		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, DepremMod.id("telefonlar"),
				FabricCreativeModeTab.builder()
						.title(Component.literal("Telefonlar"))
						.icon(() -> new ItemStack(PHONES.get(PHONES.size() - 1)))
						.displayItems((params, output) -> {
							output.accept(ModOres.PARA);
							output.accept(ModOres.MADEN);
							output.accept(ModOres.DERIN_MADEN);
							output.accept(GUCLENDIRICI);
							output.accept(TELEFON);
							for (Item phone : PHONES) {
								output.accept(phone);
							}
						})
						.build());

		CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.TOOLS_AND_UTILITIES)
				.register(tab -> {
					tab.accept(TELEFON);
					tab.accept(GUCLENDIRICI);
				});
	}
}
