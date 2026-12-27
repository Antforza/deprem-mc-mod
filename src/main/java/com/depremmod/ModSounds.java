package com.depremmod;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

public final class ModSounds {
	/** assets/deprem/sounds.json -> sounds/alarm.ogg */
	public static final SoundEvent ALARM = SoundEvent.createVariableRangeEvent(DepremMod.id("alarm"));

	private ModSounds() {}

	public static void initialize() {
		Registry.register(BuiltInRegistries.SOUND_EVENT, DepremMod.id("alarm"), ALARM);
	}
}
