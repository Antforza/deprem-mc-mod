package com.depremmod;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.server.permissions.Permissions;

import java.util.ArrayList;
import java.util.List;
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
						.then(tsunamiSizeCommand())
						.then(Commands.literal("dene").executes(DepremCommand::testTsunami)))

				.then(phoneCommand())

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

	private static final String[] PHRASE_KEYS = {
			"depremmm", "deprem_oluyor", "dikkat_deprem", "cok_kapan_tutun", "ada_deprem_oluyor"};
	private static final String[] PHRASE_TEXT = {
			"Depremmm!", "Deprem oluyor!", "Dikkat! Deprem!", "Çök, kapan, tutun!", "Ada, deprem oluyor!"};

	/** /deprem tsunami boyut 7..12 | otomatik */
	private static LiteralArgumentBuilder<CommandSourceStack> tsunamiSizeCommand() {
		LiteralArgumentBuilder<CommandSourceStack> size = Commands.literal("boyut");
		for (int i = 7; i <= 12; i++) {
			int level = i;
			size.then(Commands.literal(Integer.toString(level)).executes(ctx -> setTsunamiSize(ctx, level)));
		}
		size.then(Commands.literal("otomatik").executes(ctx -> setTsunamiSize(ctx, 0)));
		return size;
	}

	private static int setTsunamiSize(CommandContext<CommandSourceStack> ctx, int level) {
		DepremConfig.tsunamiBoyut = level;
		DepremConfig.save();
		return reply(ctx, level > 0
				? "Tsunami boyutu: " + level + " (dalga yaklaşık " + Tsunami.heightFor(level) + " blok)."
				: "Tsunami boyutu depremin şiddetine göre.");
	}

	/** /deprem telefon ... */
	private static LiteralArgumentBuilder<CommandSourceStack> phoneCommand() {
		LiteralArgumentBuilder<CommandSourceStack> speed = Commands.literal("hiz");
		for (int i = 1; i <= ModSounds.SPEEDS; i++) {
			int value = i;
			speed.then(Commands.literal(value + "x").executes(ctx -> {
				DepremConfig.telHiz = value;
				return phoneSaved(ctx);
			}));
		}

		LiteralArgumentBuilder<CommandSourceStack> voice = Commands.literal("sesli");
		voice.executes(ctx -> setAlertType(ctx, "sesli"));
		for (int i = 0; i < PHRASE_KEYS.length; i++) {
			int phrase = i;
			voice.then(Commands.literal(PHRASE_KEYS[i]).executes(ctx -> {
				DepremConfig.telSoz = phrase;
				return setAlertType(ctx, "sesli");
			}));
		}

		return Commands.literal("telefon")
				.executes(DepremCommand::phoneStatus)
				.then(Commands.literal("deneme").executes(DepremCommand::phoneTest))
				.then(Commands.literal("kilif").executes(DepremCommand::openCase)
						.then(Commands.argument("telefon", StringArgumentType.greedyString())
								.suggests((ctx, builder) -> {
									ServerPlayer player = ctx.getSource().getPlayer();
									if (player != null) {
										for (ItemStack stack : phones(player)) {
											builder.suggest(((TelefonItem) stack.getItem()).variant().name());
										}
									}
									return builder.buildFuture();
								})
								.executes(DepremCommand::openCaseByName)))
				.then(Commands.literal("tamir").executes(DepremCommand::repair))
				.then(Commands.literal("kirilma")
						.then(Commands.argument("sayi", IntegerArgumentType.integer(0, 10000))
								.executes(ctx -> setBreakLimit(ctx, IntegerArgumentType.getInteger(ctx, "sayi")))))
				.then(Commands.literal("ses")
						.executes(DepremCommand::phoneStatus)
						.then(Commands.argument("duzey", IntegerArgumentType.integer(0, 100))
								.executes(ctx -> {
									DepremConfig.telSes = IntegerArgumentType.getInteger(ctx, "duzey");
									return phoneSaved(ctx);
								}))
						.then(speed))
				.then(Commands.literal("uyari")
						.then(voice)
						.then(Commands.literal("bildirim")
								.executes(ctx -> setAlertType(ctx, "bildirim"))
								.then(Commands.argument("yazi", StringArgumentType.greedyString())
										.executes(ctx -> {
											DepremConfig.telYazi = StringArgumentType.getString(ctx, "yazi");
											return setAlertType(ctx, "bildirim");
										})))
						.then(Commands.literal("ikisi").executes(ctx -> setAlertType(ctx, "ikisi"))))
				.then(Commands.literal("tekrar")
						.then(Commands.argument("kac", IntegerArgumentType.integer(1, 10))
								.executes(ctx -> {
									DepremConfig.telTekrar = IntegerArgumentType.getInteger(ctx, "kac");
									return phoneSaved(ctx);
								})));
	}

	/** Envanterdeki (renkli model) telefonlar. */
	private static List<ItemStack> phones(ServerPlayer player) {
		List<ItemStack> list = new ArrayList<>();
		Inventory inv = player.getInventory();
		for (int i = 0; i < inv.getContainerSize(); i++) {
			if (inv.getItem(i).getItem() instanceof TelefonItem phone && phone.variant() != null) {
				list.add(inv.getItem(i));
			}
		}
		return list;
	}

	private static int openCase(CommandContext<CommandSourceStack> ctx) {
		ServerPlayer player = ctx.getSource().getPlayer();
		if (player == null || !(player.getMainHandItem().getItem() instanceof TelefonItem phone)) {
			ctx.getSource().sendFailure(Component.literal("Telefonu eline al ya da adını yaz."));
			return 0;
		}
		phone.open(player, player.getMainHandItem(), "kilif");
		return 1;
	}

	/** /deprem telefon kilif <telefonun adi> */
	private static int openCaseByName(CommandContext<CommandSourceStack> ctx) {
		ServerPlayer player = ctx.getSource().getPlayer();
		String name = StringArgumentType.getString(ctx, "telefon").trim();
		if (player != null) {
			for (ItemStack stack : phones(player)) {
				TelefonItem phone = (TelefonItem) stack.getItem();
				if (phone.variant().name().equalsIgnoreCase(name) || phone.variant().id().equalsIgnoreCase(name)
						|| phone.variant().model().name().equalsIgnoreCase(name)) {
					phone.open(player, stack, "kilif");
					return 1;
				}
			}
		}
		ctx.getSource().sendFailure(Component.literal("Envanterinde \"" + name + "\" yok."));
		return 0;
	}

	private static int setBreakLimit(CommandContext<CommandSourceStack> ctx, int value) {
		DepremConfig.telKirilma = value;
		DepremConfig.save();
		return reply(ctx, value > 0 ? "Telefon " + value + " kez shift + sağ tıkta kırılacak." : "Telefon hiç kırılmayacak.");
	}

	/** Eldeki telefonu tamir eder. */
	private static int repair(CommandContext<CommandSourceStack> ctx) {
		ServerPlayer player = ctx.getSource().getPlayer();
		if (player == null || !(player.getMainHandItem().getItem() instanceof TelefonItem)) {
			ctx.getSource().sendFailure(Component.literal("Önce telefonu eline al."));
			return 0;
		}
		ItemStack stack = player.getMainHandItem();
		stack.remove(ModComponents.KIRIK);
		stack.remove(ModComponents.KATLI);
		stack.remove(ModComponents.KATLAMA);
		return reply(ctx, "Telefon tamir edildi.");
	}

	private static int setAlertType(CommandContext<CommandSourceStack> ctx, String type) {
		DepremConfig.telUyari = type;
		return phoneSaved(ctx);
	}

	private static int phoneSaved(CommandContext<CommandSourceStack> ctx) {
		DepremConfig.save();
		return phoneStatus(ctx);
	}

	private static int phoneStatus(CommandContext<CommandSourceStack> ctx) {
		return reply(ctx, "Telefon | Ses: %" + DepremConfig.telSes
				+ " | Hız: " + DepremConfig.telHiz + "x"
				+ " | Tekrar: " + DepremConfig.telTekrar
				+ " | Uyarı: " + DepremConfig.telUyari
				+ " | Söz: " + PHRASE_TEXT[DepremConfig.telSoz]
				+ " | Yazı: " + DepremConfig.telYazi);
	}

	private static int phoneTest(CommandContext<CommandSourceStack> ctx) {
		ServerPlayer ref = reference(ctx.getSource());
		if (ref == null) {
			ctx.getSource().sendFailure(Component.literal("Oyuncu yok."));
			return 0;
		}
		if (!EarthquakeManager.hasPhone(ref)) {
			ctx.getSource().sendFailure(Component.literal("Envanterinde sağlam telefon yok."));
			return 0;
		}
		Alarm.clear();
		Alarm.start(ref);
		return 1;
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
				Tsunami.heightFor(DepremConfig.tsunamiBoyut > 0 ? DepremConfig.tsunamiBoyut : 8), 20, seconds);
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
				+ " | Tsunami boyutu: " + (DepremConfig.tsunamiBoyut > 0 ? DepremConfig.tsunamiBoyut : "otomatik")
				+ " | " + percentText());
	}
}
