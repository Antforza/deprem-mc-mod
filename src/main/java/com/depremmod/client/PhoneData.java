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
	public static String kase = "yok";
	/** Duvar kagidi: "", "foto" ya da "paint". */
	public static String wall = "";
	public static String pin = "";
	public static String note = "";
	public static final Set<String> installed = new LinkedHashSet<>();
	public static boolean setupDone;
	public static final Pic paint = new Pic(32, 56);
	public static final Pic photo = new Pic(40, 72);

	/** Su an acik olan telefonun seri numarasi. */
	private static int serial = -1;

	private PhoneData() {}

	private static Path file() {
		return FabricLoader.getInstance().getConfigDir().resolve("deprem-telefonlar").resolve(serial + ".properties");
	}

	public static int serial() {
		return serial;
	}

	/** Telefon degisince onun kendi bilgileri yuklenir; yeni telefon bostur. */
	public static void select(int id) {
		if (id == serial) {
			return;
		}
		serial = id;
		kase = "yok";
		wall = "";
		pin = "";
		note = "";
		installed.clear();
		setupDone = false;
		java.util.Arrays.fill(paint.px, 0xFFFFFFFF);
		java.util.Arrays.fill(photo.px, 0xFFFFFFFF);
		if (!Files.exists(file())) {
			return;
		}
		Properties p = new Properties();
		try (Reader r = Files.newBufferedReader(file(), StandardCharsets.UTF_8)) {
			p.load(r);
			wall = p.getProperty("duvar", "");
			pin = p.getProperty("sifre", "");
			note = p.getProperty("not", "");
			for (String s : p.getProperty("uygulamalar", "").split(",")) {
				if (!s.isEmpty()) {
					installed.add(s);
				}
			}
			setupDone = Boolean.parseBoolean(p.getProperty("kurulum"));
			paint.decode(p.getProperty("paint"));
			photo.decode(p.getProperty("foto"));
		} catch (IOException | RuntimeException e) {
			// bozuk dosya: varsayilanlarla devam
		}
	}

	public static void save() {
		Properties p = new Properties();
		p.setProperty("duvar", wall);
		p.setProperty("sifre", pin);
		p.setProperty("not", note);
		p.setProperty("uygulamalar", String.join(",", installed));
		p.setProperty("kurulum", Boolean.toString(setupDone));
		p.setProperty("paint", paint.encode());
		p.setProperty("foto", photo.encode());
		try {
			Files.createDirectories(file().getParent());
		} catch (IOException e) {
			return;
		}
		try (Writer w = Files.newBufferedWriter(file(), StandardCharsets.UTF_8)) {
			p.store(w, "Deprem telefonu");
		} catch (IOException e) {
			// kaydedilemedi: oyun devam etsin
		}
	}
}
