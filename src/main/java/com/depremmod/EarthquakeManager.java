package com.depremmod;

import com.depremmod.net.DepremStartPayload;
import com.depremmod.net.DepremStopPayload;
import net.fabricmc.fabric.api.networking.v1.PlayerLookup;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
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
		tickQuake(server);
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

	/** Telefon alarmi ile sallanti arasindaki sure (8 sn). */
	private static final int WARNING_TICKS = 160;

	private static Runnable pending;   // alarm caldi, sallanti bekliyor
	private static int warnTicks;
	private static int warnRepeatLeft;
	private static int warnRepeatTimer;
	private static int warnRepeatInterval;
	private static int running;        // sallantinin toplam tick'i, 0 = yok
	private static int elapsed;

	/**
	 * Depremi baslatir. Merkez ussu, "reference" oyuncudan rastgele bir yonde distanceKm uzakliktadir.
	 * Telefonu olan varsa once telefon bagirir, sallanti 8 saniye sonra gelir.
	 */
	public static Result trigger(MinecraftServer server, ServerPlayer reference,
								 double magnitude, double depthKm, double distanceKm, int durationTicks) {
		double angle = RNG.nextDouble() * Math.PI * 2.0;
		double epiX = reference.getX() + Math.cos(angle) * distanceKm * 1000.0;
		double epiZ = reference.getZ() + Math.sin(angle) * distanceKm * 1000.0;
		ServerLevel refLevel = (ServerLevel) reference.level();
		BlockPos refPos = reference.blockPosition();
		int duration = durationTicks > 0 ? durationTicks : QuakeMath.durationTicks(magnitude);

		// Onceki deprem varsa sessizce kapat
		pending = null;
		Yikim.clear();
		Tsunami.clear();
		finish(server, false);

		boolean phone = false;
		for (ServerPlayer p : PlayerLookup.all(server)) {
			if (p.level().dimension().equals(Level.OVERWORLD) && hasPhone(p)) {
				phone = true;
				break;
			}
		}

		Runnable quake = () -> begin(server, refLevel, refPos, epiX, epiZ, angle, magnitude, depthKm, duration);
		if (phone) {
			alertPhonePlayers(server);
			int hiz = Math.max(1, Math.min(10, DepremConfig.telefonHiz));
			warnTicks = Math.max(20, WARNING_TICKS / hiz);
			warnRepeatLeft = Math.max(0, DepremConfig.telefonUyariTekrar - 1);
			warnRepeatInterval = Math.max(5, 40 / hiz);
			warnRepeatTimer = warnRepeatInterval;
			pending = quake;
		} else {
			quake.run();
		}
		return new Result(magnitude, depthKm, distanceKm, duration / 20);
	}

	private static void begin(MinecraftServer server, ServerLevel refLevel, BlockPos refPos, double epiX, double epiZ,
							  double angle, double magnitude, double depthKm, int duration) {
		running = duration;
		elapsed = 0;
		for (ServerPlayer p : PlayerLookup.all(server)) {
			if (!p.level().dimension().equals(Level.OVERWORLD)) {
				continue;   // Nether / End'de deprem hissedilmez
			}
			double dx = epiX - p.getX();
			double dz = epiZ - p.getZ();
			double d = Math.sqrt(dx * dx + dz * dz) / 1000.0;
			double felt = QuakeMath.feltIntensity(magnitude, d, depthKm);

			ServerPlayNetworking.send(p, new DepremStartPayload(
					(float) magnitude, (float) depthKm, (float) d, (float) felt,
					duration, QuakeMath.direction(dx, dz)));
			Yikim.add((ServerLevel) p.level(), p.blockPosition(), felt, duration);
		}
		if (DepremConfig.tsunami && magnitude >= 7.0 && refLevel.dimension().equals(Level.OVERWORLD)) {
			Tsunami.start(refLevel, refPos, Math.cos(angle), Math.sin(angle),
					Tsunami.heightFor(magnitude), duration, Tsunami.arrivalSeconds());
		}
	}

	private static void tickQuake(MinecraftServer server) {
		if (pending != null) {
			if (warnRepeatLeft > 0 && --warnRepeatTimer <= 0) {
				alertPhonePlayers(server);
				warnRepeatLeft--;
				warnRepeatTimer = warnRepeatInterval;
			}
			if (--warnTicks <= 0) {
				Runnable quake = pending;
				pending = null;
				warnRepeatLeft = 0;
				quake.run();
			}
		} else if (running > 0 && ++elapsed >= running) {
			finish(server, true);
		}
	}

	private static void alertPhonePlayers(MinecraftServer server) {
		float volume = Math.max(0.0F, Math.min(1.0F, DepremConfig.telefonSesDuzeyi / 100.0F));
		float pitch = Math.min(2.0F, 0.8F + DepremConfig.telefonHiz * 0.2F);
		String text = DepremConfig.telefonUyariMetni;
		Component msg = Component.literal("§c[TELEFON UYARISI] §f" + text);
		for (ServerPlayer p : PlayerLookup.all(server)) {
			if (p.level().dimension().equals(Level.OVERWORLD) && hasPhone(p)) {
				if (volume > 0.0F) {
					((ServerLevel) p.level()).playSound(null, p.blockPosition(), ModSounds.ALARM,
							SoundSource.PLAYERS, volume, pitch);
				}
				if (DepremConfig.telefonBildirim == 2) {
					// Bildirim 2: Ekran ortasinda buyuk uyari (Actionbar + sohbet yerine)
					p.sendSystemMessage(Component.literal("§4§l⚠ " + text), true);
				} else {
					// Bildirim 1: Sohbet + Actionbar
					p.sendSystemMessage(msg);
					p.sendSystemMessage(msg, true);
				}
			}
		}
	}

	/** Sallanti biter; istenirse ne kadar surdugu yazilir. */
	private static void finish(MinecraftServer server, boolean announce) {
		if (running <= 0) {
			return;
		}
		int seconds = Math.round(elapsed / 20.0F);
		running = 0;
		for (ServerPlayer p : PlayerLookup.all(server)) {
			ServerPlayNetworking.send(p, new DepremStopPayload(seconds));
			if (announce && p.level().dimension().equals(Level.OVERWORLD)) {
				p.sendSystemMessage(Component.literal("Sallantı süresi: " + seconds + " sn"));
			}
		}
	}

	public static void stop(MinecraftServer server) {
		pending = null;
		Yikim.clear();
		Tsunami.clear();
		finish(server, true);
	}

	/** Dunya kapaninca. */
	public static void reset() {
		pending = null;
		running = 0;
		ticksUntilNext = -1;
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

	public static String f1(double v) {
		return String.format(Locale.ROOT, "%.1f", v);
	}
}
