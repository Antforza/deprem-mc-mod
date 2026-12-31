package com.depremmod;

import com.depremmod.client.PhoneModels;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.fabricmc.fabric.api.creativetab.v1.FabricCreativeModeTab;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;

import java.util.ArrayList;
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

	private ModItems() {}

	private static Item register(ResourceKey<Item> key, Function<Item.Properties, Item> factory, Item.Properties props) {
		Item item = factory.apply(props.setId(key));
		Registry.register(BuiltInRegistries.ITEM, key, item);
		return item;
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, DepremMod.id("telefonlar"),
				FabricCreativeModeTab.builder()
						.title(Component.literal("Telefonlar"))
						.icon(() -> new ItemStack(PHONES.get(PHONES.size() - 1)))
						.displayItems((params, output) -> {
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
