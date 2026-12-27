package com.depremmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

import java.util.Random;

/**
 * /deprem start [siddet] [derinlik_km] [uzaklik_km] [saniye]
 * /deprem stop | rastgele | durum
 * /deprem otomatik ac|kapat
 * /deprem aralik <min_dk> <max_dk>
 * /deprem yuzde <hafif> <orta> <guclu> <buyuk>
 * /deprem yikim ac|kapat
 * /deprem tsunami ac|kapat|<yukseklik>
 */
public final class DepremCommand {
	private static final Random RNG = new Random();

	private DepremCommand() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("deprem")
				.requires(src -> src.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER))

				.then(Commands.literal("start")
						.executes(ctx -> start(ctx, 5.0, -1, -1, -1))
						.then(Commands.argument("siddet", DoubleArgumentType.doubleArg(1.0, 12.0))
								.executes(ctx -> start(ctx, num(ctx, "siddet"), -1, -1, -1))
								.then(Commands.argument("derinlik_km", DoubleArgumentType.doubleArg(1.0, 700.0))
										.executes(ctx -> start(ctx, num(ctx, "siddet"), num(ctx, "derinlik_km"), -1, -1))
										.then(Commands.argument("uzaklik_km", DoubleArgumentType.doubleArg(0.0, 1000.0))
												.executes(ctx -> start(ctx, num(ctx, "siddet"), num(ctx, "derinlik_km"),
														num(ctx, "uzaklik_km"), -1))
												.then(Commands.argument("saniye", IntegerArgumentType.integer(3, 180))
														.executes(ctx -> start(ctx, num(ctx, "siddet"), num(ctx, "derinlik_km"),
																num(ctx, "uzaklik_km"),
																IntegerArgumentType.getInteger(ctx, "saniye")))))))) 

				.then(Commands.literal("stop").executes(DepremCommand::stop))

				.then(Commands.literal("rastgele").executes(DepremCommand::random))

				.then(Commands.literal("otomatik")
						.then(Commands.literal("ac").executes(ctx -> setAuto(ctx, true)))
						.then(Commands.literal("kapat").executes(ctx -> setAuto(ctx, false))))

				.then(Commands.literal("yikim")
						.then(Commands.literal("ac").executes(ctx -> setCollapse(ctx, true)))
						.then(Commands.literal("kapat").executes(ctx -> setCollapse(ctx, false))))

				.then(Commands.literal("tsunami")
						.then(Commands.literal("ac").executes(ctx -> setTsunami(ctx, true)))
						.then(Commands.literal("kapat").executes(ctx -> setTsunami(ctx, false)))
						.then(Commands.literal("sure")
								.then(Commands.argument("saniye", IntegerArgumentType.integer(1, 5))
										.executes(ctx -> setTsunamiTime(ctx, IntegerArgumentType.getInteger(ctx, "saniye"))))
								.then(Commands.literal("rastgele").executes(ctx -> setTsunamiTime(ctx, 0))))
						.then(Commands.argument("yukseklik", IntegerArgumentType.integer(2, 20))
								.executes(DepremCommand::testTsunami)))

				.then(Commands.literal("aralik")
						.then(Commands.argument("min", IntegerArgumentType.integer(1, 600))
								.then(Commands.argument("max", IntegerArgumentType.integer(1, 600))
										.executes(DepremCommand::setInterval))))

				.then(Commands.literal("yuzde")
						.then(Commands.argument("hafif", IntegerArgumentType.integer(0, 100))
								.then(Commands.argument("orta", IntegerArgumentType.integer(0, 100))
										.then(Commands.argument("guclu", IntegerArgumentType.integer(0, 100))
												.then(Commands.argument("buyuk", IntegerArgumentType.integer(0, 100))
														.executes(DepremCommand::setPercent))))))

				.then(Commands.literal("durum").executes(DepremCommand::status)));
	}

	private static double num(CommandContext<CommandSourceStack> ctx, String name) {
		return DoubleArgumentType.getDouble(ctx, name);
	}

	/** Cevaplari sadece komutu yazan gorur. */
	private static int reply(CommandContext<CommandSourceStack> ctx, String text) {
		ctx.getSource().sendSuccess(() -> Component.literal(text), false);
		return 1;
	}

	private static ServerPlayer reference(CommandSourceStack src) {
		ServerPlayer ref = src.getPlayer();
		return ref != null ? ref : EarthquakeManager.anyOverworldPlayer(src.getServer());
	}

	private static int start(CommandContext<CommandSourceStack> ctx, double magnitude, double depth,
							 double distance, int seconds) {
		CommandSourceStack src = ctx.getSource();
		MinecraftServer server = src.getServer();
		ServerPlayer ref = reference(src);
		if (ref == null) {
			src.sendFailure(Component.literal("Overworld'de deprem hissedecek oyuncu yok."));
			return 0;
		}

		double depthKm = depth >= 0 ? depth : 5.0 + RNG.nextDouble() * 15.0;
		double distKm = distance >= 0 ? distance : 8.0 + RNG.nextDouble() * 17.0;

		EarthquakeManager.Result r = EarthquakeManager.trigger(server, ref, magnitude, depthKm, distKm,
				seconds > 0 ? seconds * 20 : -1);
		return reply(ctx, "Şiddet: " + EarthquakeManager.f1(r.magnitude())
				+ " | Derinlik: " + EarthquakeManager.f1(r.depthKm()) + " km"
				+ " | Uzaklık: " + EarthquakeManager.f1(r.distanceKm()) + " km");
	}

	private static int stop(CommandContext<CommandSourceStack> ctx) {
		EarthquakeManager.stop(ctx.getSource().getServer());
		return reply(ctx, "Durduruldu.");
	}

	private static int random(CommandContext<CommandSourceStack> ctx) {
		EarthquakeManager.Result r = EarthquakeManager.triggerRandom(ctx.getSource().getServer());
		if (r == null) {
			ctx.getSource().sendFailure(Component.literal("Overworld'de oyuncu yok."));
			return 0;
		}
		return 1;
	}

	private static int setAuto(CommandContext<CommandSourceStack> ctx, boolean on) {
		DepremConfig.autoEnabled = on;
		DepremConfig.save();
		EarthquakeManager.resetTimer();
		return reply(ctx, on
				? "Kendiliğinden deprem AÇIK (" + DepremConfig.minMinutes + "-" + DepremConfig.maxMinutes + " dk arayla)."
				: "Kendiliğinden deprem KAPALI.");
	}

	private static int setCollapse(CommandContext<CommandSourceStack> ctx, boolean on) {
		DepremConfig.yikim = on;
		DepremConfig.save();
		if (!on) {
			Yikim.clear();
		}
		return reply(ctx, on
				? "Yıkım AÇIK. Güçlendirme Aleti ile güçlendirilen bloklar yıkılmaz."
				: "Yıkım KAPALI.");
	}

	private static int setTsunami(CommandContext<CommandSourceStack> ctx, boolean on) {
		DepremConfig.tsunami = on;
		DepremConfig.save();
		if (!on) {
			Tsunami.clear();
		}
		return reply(ctx, on ? "Tsunami AÇIK (7 ve üstü depremlerde)." : "Tsunami KAPALI.");
	}

	private static int setTsunamiTime(CommandContext<CommandSourceStack> ctx, int seconds) {
		DepremConfig.tsunamiSure = seconds;
		DepremConfig.save();
		return reply(ctx, "Tsunami sallantı bitince " + tsunamiTimeText() + " sonra gelecek.");
	}

	private static String tsunamiTimeText() {
		return DepremConfig.tsunamiSure > 0 ? DepremConfig.tsunamiSure + " sn" : "1-5 sn (rastgele)";
	}

	private static int testTsunami(CommandContext<CommandSourceStack> ctx) {
		ServerPlayer ref = reference(ctx.getSource());
		if (ref == null) {
			ctx.getSource().sendFailure(Component.literal("Overworld'de oyuncu yok."));
			return 0;
		}
		double angle = RNG.nextDouble() * Math.PI * 2.0;
		int seconds = Tsunami.arrivalSeconds();
		Tsunami.start((ServerLevel) ref.level(), ref.blockPosition(), Math.cos(angle), Math.sin(angle),
				IntegerArgumentType.getInteger(ctx, "yukseklik"), 20, seconds);
		return reply(ctx, "Tsunami " + seconds + " saniyede geliyor.");
	}

	private static int setInterval(CommandContext<CommandSourceStack> ctx) {
		int a = IntegerArgumentType.getInteger(ctx, "min");
		int b = IntegerArgumentType.getInteger(ctx, "max");
		DepremConfig.minMinutes = Math.min(a, b);
		DepremConfig.maxMinutes = Math.max(a, b);
		DepremConfig.save();
		EarthquakeManager.resetTimer();
		return reply(ctx, "Otomatik depremler artık " + DepremConfig.minMinutes + "-"
				+ DepremConfig.maxMinutes + " dakika arayla olacak.");
	}

	private static int setPercent(CommandContext<CommandSourceStack> ctx) {
		int a = IntegerArgumentType.getInteger(ctx, "hafif");
		int b = IntegerArgumentType.getInteger(ctx, "orta");
		int c = IntegerArgumentType.getInteger(ctx, "guclu");
		int d = IntegerArgumentType.getInteger(ctx, "buyuk");
		if (a + b + c + d != 100) {
			ctx.getSource().sendFailure(Component.literal("Dört sayının toplamı 100 olmalı. Şu an: " + (a + b + c + d)));
			return 0;
		}
		DepremConfig.hafif = a;
		DepremConfig.orta = b;
		DepremConfig.guclu = c;
		DepremConfig.buyuk = d;
		DepremConfig.save();
		return reply(ctx, percentText());
	}

	private static String percentText() {
		return "Hafif %" + DepremConfig.hafif + ", orta %" + DepremConfig.orta
				+ ", güçlü %" + DepremConfig.guclu + ", büyük %" + DepremConfig.buyuk;
	}

	private static int status(CommandContext<CommandSourceStack> ctx) {
		return reply(ctx, "Otomatik: " + (DepremConfig.autoEnabled ? "açık" : "kapalı")
				+ " (" + DepremConfig.minMinutes + "-" + DepremConfig.maxMinutes + " dk)"
				+ " | Yıkım: " + (DepremConfig.yikim ? "açık" : "kapalı")
				+ " | Tsunami: " + (DepremConfig.tsunami ? "açık, " + tsunamiTimeText() : "kapalı")
				+ " | " + percentText());
	}
}
