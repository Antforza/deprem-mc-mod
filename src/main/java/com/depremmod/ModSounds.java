package com.depremmod;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Telefon sesleri: her soz icin 1x-10x hizinda ayri kayit (assets/deprem/sounds/tel). */
public final class ModSounds {
	public static final int PHRASES = 5;
	public static final int SPEEDS = 10;
	/** Her kaydin suresi (tick): [soz][hiz-1] */
	public static final int[][] LENGTHS = {
			{23, 12, 8, 6, 5, 5, 4, 3, 3, 3},
			{26, 14, 9, 7, 6, 5, 5, 4, 3, 3},
			{41, 21, 14, 11, 9, 8, 7, 6, 6, 5},
			{46, 23, 16, 12, 10, 8, 7, 6, 6, 5},
			{43, 22, 15, 11, 9, 8, 7, 6, 6, 5}
	};

	private static final SoundEvent[][] VOICE = new SoundEvent[PHRASES][SPEEDS];
	public static final SoundEvent DING = SoundEvent.createVariableRangeEvent(DepremMod.id("ding"));
	/** Piyano ve katlama sesi. */
	public static final SoundEvent NOTA = SoundEvent.createVariableRangeEvent(DepremMod.id("nota"));

	private ModSounds() {}

	public static SoundEvent voice(int phrase, int speed) {
		return VOICE[phrase][speed - 1];
	}

	public static void initialize() {
		Registry.register(BuiltInRegistries.SOUND_EVENT, DepremMod.id("ding"), DING);
		Registry.register(BuiltInRegistries.SOUND_EVENT, DepremMod.id("nota"), NOTA);
		for (int p = 0; p < PHRASES; p++) {
			for (int s = 1; s <= SPEEDS; s++) {
				String name = "tel_" + p + "_" + s;
				VOICE[p][s - 1] = SoundEvent.createVariableRangeEvent(DepremMod.id(name));
				Registry.register(BuiltInRegistries.SOUND_EVENT, DepremMod.id(name), VOICE[p][s - 1]);
			}
		}
	}
}
