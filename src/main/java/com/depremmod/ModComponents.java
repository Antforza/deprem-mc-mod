package com.depremmod;

import com.depremmod.client.PhoneModels;
import com.mojang.serialization.Codec;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.codec.ByteBufCodecs;

import java.util.ArrayList;
import java.util.List;

/** Her telefon esyasinin kendi durumu: katli mi, kirik mi, kac kez katlandi. */
public final class ModComponents {
	public static final DataComponentType<Boolean> KATLI =
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build();
	public static final DataComponentType<Boolean> KIRIK =
			DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build();
	public static final DataComponentType<Integer> KATLAMA =
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();

	/** Her telefonun seri numarasi: uygulamalar, sifre, kilif bu numaraya kaydedilir. */
	public static final DataComponentType<Integer> SERI =
			DataComponentType.<Integer>builder().persistent(Codec.INT).networkSynchronized(ByteBufCodecs.VAR_INT).build();

	/** Takili kilif: her kilif cesidi icin bir isaret (PhoneModels.CASES sirasiyla). */
	public static final List<DataComponentType<Boolean>> KILIFLAR = new ArrayList<>();

	private ModComponents() {}

	public static void initialize() {
		Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, DepremMod.id("katli"), KATLI);
		Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, DepremMod.id("kirik"), KIRIK);
		Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, DepremMod.id("katlama"), KATLAMA);
		Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, DepremMod.id("seri"), SERI);
		for (String[] c : PhoneModels.CASES) {
			DataComponentType<Boolean> type =
					DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build();
			Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, DepremMod.id("kilif_" + c[0]), type);
			KILIFLAR.add(type);
		}
	}
}
