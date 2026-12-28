package com.depremmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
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
 * /deprem tsunami ac|kapat|sure|boyut <7-12|otomatik>|<yukseklik>
 * /deprem telefon ses ses_duzeyi <0-100>
 * /deprem telefon ses deprem_uyari bildirim <bildirim1|bildirim2>
 * /deprem telefon ses hiz <1x..10x>
 * /deprem telefon deprem_uyarisi sesli_uyari <metin> <tekrar>
 */
public final class DepremCommand {
	private static final Random RNG = new Random();

	private DepremCommand() {}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		var hizNode = Commands.literal("hiz");
		for (int i = 1; i <= 10; i++) {
			final int val = i;
			hizNode.then(Commands.literal(i + "x").executes(ctx -> setPhoneSpeed(ctx, val)));
		}

		var boyutNode = Commands.literal("boyut")
				.then(Commands.literal("otomatik").executes(ctx -> setTsunamiSize(ctx, 0)));
		for (int i = 7; i <= 12; i++) {
			final int val = i;
			boyutNode.then(Commands.literal(Integer.toString(i)).executes(ctx -> setTsunamiSize(ctx, val)));
		}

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
						.then(boyutNode)
						.then(Commands.argument("yukseklik", IntegerArgumentType.integer(2, 20))
								.executes(DepremCommand::testTsunami)))

				.then(Commands.literal("telefon")
						.then(Commands.literal("ses")
								.then(Commands.literal("ses_duzeyi")
										.then(Commands.argument("yuzde", IntegerArgumentType.integer(0, 100))
												.executes(ctx -> setPhoneVolume(ctx, IntegerArgumentType.getInteger(ctx, "yuzde")))))
								.then(Commands.literal("deprem_uyari")
										.then(Commands.literal("bildirim")
												.then(Commands.literal("bildirim1").executes(ctx -> setPhoneNotify(ctx, 1)))
												.then(Commands.literal("bildirim2").executes(ctx -> setPhoneNotify(ctx, 2)))))
								.then(hizNode))
						.then(Commands.literal("deprem_uyarisi")
								.then(Commands.literal("sesli_uyari")
										.then(Commands.argument("metin", StringArgumentType.string())
												.executes(ctx -> setPhoneAlertText(ctx, StringArgumentType.getString(ctx, "metin"), 1))
												.then(Commands.argument("tekrar", IntegerArgumentType.integer(1, 20))
														.executes(ctx -> setPhoneAlertText(ctx,
																StringArgumentType.getString(ctx, "metin"),
																IntegerArgumentType.getInteger(ctx, "tekrar"))))))))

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

	private static int setTsunamiSize(CommandContext<CommandSourceStack> ctx, int size) {
		DepremConfig.tsunamiBoyut = size;
		DepremConfig.save();
		return reply(ctx, size == 0
				? "Tsunami boyutu: Otomatik (deprem şiddetine göre)."
				: "Tsunami boyutu şiddeti " + size + " olarak ayarlandı.");
	}

	private static int setPhoneVolume(CommandContext<CommandSourceStack> ctx, int percent) {
		DepremConfig.telefonSesDuzeyi = percent;
		DepremConfig.save();
		return reply(ctx, "Telefon ses düzeyi: %" + percent);
	}

	private static int setPhoneNotify(CommandContext<CommandSourceStack> ctx, int mode) {
		DepremConfig.telefonBildirim = mode;
		DepremConfig.save();
		String label = (mode == 2) ? "Bildirim 2 (Ekran ortası büyük uyarı)" : "Bildirim 1 (Sohbet + ekran altı)";
		return reply(ctx, "Telefon uyarı modu: " + label);
	}

	private static int setPhoneSpeed(CommandContext<CommandSourceStack> ctx, int speed) {
		DepremConfig.telefonHiz = speed;
		DepremConfig.save();
		return reply(ctx, "Telefon uyarı hızı: " + speed + "x");
	}

	private static int setPhoneAlertText(CommandContext<CommandSourceStack> ctx, String text, int repeat) {
		DepremConfig.telefonUyariMetni = text;
		DepremConfig.telefonUyariTekrar = repeat;
		DepremConfig.save();
		return reply(ctx, "Telefon sesli uyarı metni: "" + text + "" (" + repeat + " kere)");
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
				+ " | Tsunami boyut: " + (DepremConfig.tsunamiBoyut == 0 ? "otomatik" : DepremConfig.tsunamiBoyut)
				+ " | Tel ses: %" + DepremConfig.telefonSesDuzeyi
				+ ", hız: " + DepremConfig.telefonHiz + "x"
				+ ", bildirim: " + DepremConfig.telefonBildirim
				+ ", tekrar: " + DepremConfig.telefonUyariTekrar
				+ " | " + percentText());
	}
}
