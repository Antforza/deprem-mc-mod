package com.depremmod.client;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashSet;
import java.util.Properties;
import java.util.Set;

/** Telefonun ayarlari: config/deprem-telefon.properties */
public final class PhoneData {
	public static String model = "iPhone 18 Pro Max";
	public static String kase = "yok";
	public static String pin = "";
	public static String note = "";
	public static final Set<String> installed = new LinkedHashSet<>();
	public static boolean closed;
	public static boolean broken;
	public static boolean setupDone;
	public static int toggles;
	/** Kac kez shift + sag tikta ekran kirilsin (0 = hic). */
	public static int breakAfter = 10;
	public static final Pic paint = new Pic(32, 56);
	public static final Pic photo = new Pic(40, 72);

	private static boolean loaded;

	private PhoneData() {}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("deprem-telefon.properties");
	}

	public static void load() {
		if (loaded) {
			return;
		}
		loaded = true;
		if (!Files.exists(file())) {
			return;
		}
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
			p.load(r);
			model = p.getProperty("model", model);
			kase = p.getProperty("kilif", kase);
			pin = p.getProperty("sifre", "");
			note = p.getProperty("not", "");
			for (String s : p.getProperty("uygulamalar", "").split(",")) {
				if (!s.isEmpty()) {
					installed.add(s);
				}
			}
			closed = Boolean.parseBoolean(p.getProperty("kapali"));
			broken = Boolean.parseBoolean(p.getProperty("kirik"));
			setupDone = Boolean.parseBoolean(p.getProperty("kurulum"));
			toggles = Integer.parseInt(p.getProperty("sayac", "0"));
			breakAfter = Integer.parseInt(p.getProperty("kirilma", "10"));
			paint.decode(p.getProperty("paint"));
			photo.decode(p.getProperty("foto"));
		} catch (IOException | RuntimeException e) {
			// bozuk dosya: varsayilanlarla devam
		}
	}

	public static void save() {
		Properties p = new Properties();
		p.setProperty("model", model);
		p.setProperty("kilif", kase);
		p.setProperty("sifre", pin);
		p.setProperty("not", note);
		p.setProperty("uygulamalar", String.join(",", installed));
		p.setProperty("kapali", Boolean.toString(closed));
		p.setProperty("kirik", Boolean.toString(broken));
		p.setProperty("kurulum", Boolean.toString(setupDone));
		p.setProperty("sayac", Integer.toString(toggles));
		p.setProperty("kirilma", Integer.toString(breakAfter));
		p.setProperty("paint", paint.encode());
		p.setProperty("foto", photo.encode());
		try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
			p.store(w, "Deprem telefonu");
		} catch (IOException e) {
			// kaydedilemedi: oyun devam etsin
		}
	}
}
