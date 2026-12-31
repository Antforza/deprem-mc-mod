package com.depremmod;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

import java.util.ArrayList;
import java.util.List;

/** Telefonun uyarisi: ayarlanan turde, hizda ve sayida calar. */
public final class Alarm {
	private static final List<Ring> RINGS = new ArrayList<>();

	private static final class Ring {
		ServerPlayer player;
		int left;
		int wait;
	}

	private Alarm() {}

	public static void start(ServerPlayer player) {
		Ring r = new Ring();
		r.player = player;
		r.left = DepremConfig.telTekrar;
		RINGS.add(r);
	}

	public static void clear() {
		RINGS.clear();
	}

	public static void tick() {
		for (int i = RINGS.size() - 1; i >= 0; i--) {
			Ring r = RINGS.get(i);
			if (r.player.isRemoved() || !EarthquakeManager.hasPhone(r.player)) {
				RINGS.remove(i);
				continue;
			}
			if (r.wait > 0) {
				r.wait--;
				continue;
			}
			r.wait = play(r.player);
			if (--r.left <= 0) {
				RINGS.remove(i);
			}
		}
	}

	/** Bir kez uyarir; sonraki uyariya kadar beklenecek tick sayisini dondurur. */
	private static int play(ServerPlayer p) {
		boolean voice = !DepremConfig.telUyari.equals("bildirim");
		boolean text = !DepremConfig.telUyari.equals("sesli");
		int speed = DepremConfig.telHiz;
		float volume = DepremConfig.telSes / 100.0F;

		if (volume > 0.0F) {
			SoundEvent sound = voice ? ModSounds.voice(DepremConfig.telSoz, speed) : ModSounds.DING;
			((ServerLevel) p.level()).playSound(null, p.blockPosition(), sound, SoundSource.PLAYERS, volume, 1.0F);
		}
		if (text) {
			p.sendSystemMessage(Component.literal("[Telefon] " + DepremConfig.telYazi));
		}
		int length = voice ? ModSounds.LENGTHS[DepremConfig.telSoz][speed - 1] : Math.max(2, 8 / speed);
		return length + Math.max(1, 10 / speed);
	}
}
