package com.depremmod;

import com.depremmod.net.DepremStartPayload;
import com.depremmod.net.DepremStopPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Sunucu tarafi: depremi baslatir, durdurur, rastgele deprem zamanlayicisini yonetir. */
public final class EarthquakeManager {
	private static final Random RNG = new Random();
	private static int ticksUntilNext = -1;

	private EarthquakeManager() {}

	public record Result(double magnitude, double depthKm, double distanceKm, int seconds) {}

	// ---------------------------------------------------------------- zamanlayici

	public static void resetTimer() {
		ticksUntilNext = -1;
	}

	private static int rollDelayTicks() {
		int min = Math.max(1, DepremConfig.minMinutes);
		int max = Math.max(min, DepremConfig.maxMinutes);
		double minutes = min + RNG.nextDouble() * (max - min);
		return (int) (minutes * 60.0 * 20.0);
	}

	public static void tick(MinecraftServer server) {
		if (!DepremConfig.autoEnabled) {
			ticksUntilNext = -1;
			return;
		}
		if (PlayerLookup.all(server).isEmpty()) {
			return;
		}
		if (ticksUntilNext < 0) {
			ticksUntilNext = rollDelayTicks();
		}
		ticksUntilNext--;
		if (ticksUntilNext <= 0) {
			ticksUntilNext = rollDelayTicks();
			triggerRandom(server);
		}
	}

	// ---------------------------------------------------------------- rastgele deprem

	/** Yuzdeler /deprem yuzde ile ayarlanir. */
	public static double randomMagnitude() {
		int total = DepremConfig.hafif + DepremConfig.orta + DepremConfig.guclu + DepremConfig.buyuk;
		int r = RNG.nextInt(Math.max(1, total));
		if (r < DepremConfig.hafif) return 2.0 + RNG.nextDouble() * 1.9;
		r -= DepremConfig.hafif;
		if (r < DepremConfig.orta) return 4.0 + RNG.nextDouble() * 1.4;
		r -= DepremConfig.orta;
		if (r < DepremConfig.guclu) return 5.5 + RNG.nextDouble() * 1.4;
		return 7.0 + RNG.nextDouble() * 3.0;
	}

	public static double randomDepth() {
		if (RNG.nextDouble() < 0.07) {
			return 60.0 + RNG.nextDouble() * 90.0;   // nadir derin deprem
		}
		return 4.0 + RNG.nextDouble() * 26.0;
	}

	public static double randomDistanceFor(double magnitude) {
		double min;
		double max;
		if (magnitude < 4.0) { min = 3; max = 30; }
		else if (magnitude < 5.5) { min = 8; max = 50; }
		else if (magnitude < 7.0) { min = 10; max = 60; }
		else { min = 10; max = 80; }
		return min + RNG.nextDouble() * (max - min);
	}

	/** Rastgele bir deprem baslatir. Oyuncu yoksa null doner. */
	public static Result triggerRandom(MinecraftServer server) {
		ServerPlayer ref = anyOverworldPlayer(server);
		if (ref == null) {
			return null;
		}
		double mag = randomMagnitude();
		return trigger(server, ref, mag, randomDepth(), randomDistanceFor(mag), -1);
	}

	/** Verilen oyuncudan bagimsiz, herhangi bir Overworld oyuncusu (rastgele). */
	public static ServerPlayer anyOverworldPlayer(MinecraftServer server) {
		List<ServerPlayer> candidates = new ArrayList<>();
		for (ServerPlayer p : PlayerLookup.all(server)) {
			if (p.level().dimension().equals(Level.OVERWORLD)) {
				candidates.add(p);
			}
		}
		if (candidates.isEmpty()) {
			return null;
		}
		return candidates.get(RNG.nextInt(candidates.size()));
	}

	// ---------------------------------------------------------------- baslat / durdur

	/**
	 * Depremi baslatir. Merkez ussu, "reference" oyuncudan rastgele bir yonde distanceKm uzakliktadir.
	 * Her oyuncu kendi mesafesine gore etkilenir.
	 */
	public static Result trigger(MinecraftServer server, ServerPlayer reference,
								 double magnitude, double depthKm, double distanceKm, int durationTicks) {
		double angle = RNG.nextDouble() * Math.PI * 2.0;
		double epiX = reference.getX() + Math.cos(angle) * distanceKm * 1000.0;
		double epiZ = reference.getZ() + Math.sin(angle) * distanceKm * 1000.0;

		Yikim.clear();
		Tsunami.clear();
		int duration = durationTicks > 0 ? durationTicks : QuakeMath.durationTicks(magnitude);
		for (ServerPlayer p : PlayerLookup.all(server)) {
			if (!p.level().dimension().equals(Level.OVERWORLD)) {
				continue;   // Nether / End'de deprem hissedilmez
			}
			double dx = epiX - p.getX();
			double dz = epiZ - p.getZ();
			double d = Math.sqrt(dx * dx + dz * dz) / 1000.0;
			double felt = QuakeMath.feltIntensity(magnitude, d, depthKm);

			DepremStartPayload payload = new DepremStartPayload(
					(float) magnitude, (float) depthKm, (float) d, (float) felt,
					duration, QuakeMath.direction(dx, dz));

			ServerPlayNetworking.send(p, payload);
			if (hasPhone(p)) {
				notifyPhone(p, payload);
			}
			Yikim.add((ServerLevel) p.level(), p.blockPosition(), felt, payload.durationTicks());
		}
		if (DepremConfig.tsunami && magnitude >= 7.0 && reference.level().dimension().equals(Level.OVERWORLD)) {
			Tsunami.start((ServerLevel) reference.level(), reference.blockPosition(), Math.cos(angle), Math.sin(angle),
					Tsunami.heightFor(magnitude), duration / 2 + 200);
		}
		return new Result(magnitude, depthKm, distanceKm, duration / 20);
	}

	public static void stop(MinecraftServer server) {
		Yikim.clear();
		Tsunami.clear();
		for (ServerPlayer p : PlayerLookup.all(server)) {
			ServerPlayNetworking.send(p, DepremStopPayload.INSTANCE);
		}
	}

	// ---------------------------------------------------------------- telefon

	private static boolean hasPhone(ServerPlayer p) {
		Inventory inv = p.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (inv.getItem(i).is(ModItems.TELEFON)) {
				return true;
			}
		}
		return false;
	}

	/** Telefon alarm calar. Siddet bilerek yazilmaz. */
	private static void notifyPhone(ServerPlayer p, DepremStartPayload d) {
		p.sendSystemMessage(Component.literal("[Deprem Telefonu] DEPREMMM! Ada, deprem oluyor! ("
				+ (d.durationTicks() / 20) + " saniye)"));
		((ServerLevel) p.level()).playSound(null, p.blockPosition(), ModSounds.ALARM, SoundSource.PLAYERS, 1.0F, 1.0F);
	}

	public static String f1(double v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}
}
