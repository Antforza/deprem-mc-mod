package com.depremmod;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

/** config/deprem.properties dosyasinda saklanan ayarlar. */
public final class DepremConfig {
	/** Kendiliginden (rastgele) deprem olsun mu? */
	public static boolean autoEnabled = true;
	/** Iki otomatik deprem arasi en az / en cok bekleme (dakika). */
	public static int minMinutes = 10;
	public static int maxMinutes = 30;
	/** Guclu depremlerde yapilar yikilsin mi? Varsayilan kapali. */
	public static boolean yikim = false;
	/** 7 ve ustu depremlerde tsunami gelsin mi? */
	public static boolean tsunami = true;
	/** Sallanti bitince dalga kac saniyede gelsin (1-5). 0 = her seferinde rastgele. */
	public static int tsunamiSure = 0;
	/** Tsunami boyutu: 7-12. 0 = depremin siddetine gore. */
	public static int tsunamiBoyut = 0;
	/** Telefon: ses duzeyi 0-100, hiz 1-10, tekrar 1-10. */
	public static int telSes = 100;
	public static int telHiz = 1;
	public static int telTekrar = 3;
	/** sesli, bildirim veya ikisi */
	public static String telUyari = "sesli";
	/** Sesli uyarida hangi soz (0-4). */
	public static int telSoz = 0;
	public static String telYazi = "DEPREMMM!";
	/** Kac kez shift + sag tikta telefon kirilsin (0 = hic). */
	public static int telKirilma = 10;
	/** Otomatik depremlerde yuzdeler (toplam 100). */
	public static int hafif = 45;
	public static int orta = 35;
	public static int guclu = 15;
	public static int buyuk = 5;

	private DepremConfig() {}

	private static Path path() {
		return FabricLoader.getInstance().getConfigDir().resolve("deprem.properties");
	}

	public static void load() {
		Path p = path();
		if (!Files.exists(p)) {
			save();
			return;
		}
		Properties props = new Properties();
		try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) {
			props.load(r);
			autoEnabled = Boolean.parseBoolean(props.getProperty("otomatik", "true"));
			yikim = Boolean.parseBoolean(props.getProperty("yikim", "false"));
			tsunami = Boolean.parseBoolean(props.getProperty("tsunami", "true"));
			tsunamiSure = Math.min(5, parse(props.getProperty("tsunami_sure"), 0));
			int boyut = parse(props.getProperty("tsunami_boyut"), 0);
			tsunamiBoyut = boyut >= 7 ? Math.min(12, boyut) : 0;
			telSes = Math.min(100, parse(props.getProperty("telefon_ses"), 100));
			telHiz = Math.max(1, Math.min(10, parse(props.getProperty("telefon_hiz"), 1)));
			telTekrar = Math.max(1, Math.min(10, parse(props.getProperty("telefon_tekrar"), 3)));
			telSoz = Math.min(ModSounds.PHRASES - 1, parse(props.getProperty("telefon_soz"), 0));
			telUyari = props.getProperty("telefon_uyari", "sesli");
			telYazi = props.getProperty("telefon_yazi", "DEPREMMM!");
			telKirilma = Math.min(10000, parse(props.getProperty("telefon_kirilma"), 10));
			minMinutes = Math.max(1, parse(props.getProperty("min_dakika"), 10));
			maxMinutes = Math.max(minMinutes, parse(props.getProperty("max_dakika"), 30));
			hafif = parse(props.getProperty("yuzde_hafif"), 45);
			orta = parse(props.getProperty("yuzde_orta"), 35);
			guclu = parse(props.getProperty("yuzde_guclu"), 15);
			buyuk = parse(props.getProperty("yuzde_buyuk"), 5);
		} catch (IOException | RuntimeException e) {
			DepremMod.LOGGER.warn("deprem.properties okunamadi, varsayilanlar kullaniliyor", e);
		}
	}

	public static void save() {
		Properties props = new Properties();
		props.setProperty("otomatik", Boolean.toString(autoEnabled));
		props.setProperty("yikim", Boolean.toString(yikim));
		props.setProperty("tsunami", Boolean.toString(tsunami));
		props.setProperty("tsunami_sure", Integer.toString(tsunamiSure));
		props.setProperty("tsunami_boyut", Integer.toString(tsunamiBoyut));
		props.setProperty("telefon_ses", Integer.toString(telSes));
		props.setProperty("telefon_hiz", Integer.toString(telHiz));
		props.setProperty("telefon_tekrar", Integer.toString(telTekrar));
		props.setProperty("telefon_soz", Integer.toString(telSoz));
		props.setProperty("telefon_uyari", telUyari);
		props.setProperty("telefon_yazi", telYazi);
		props.setProperty("telefon_kirilma", Integer.toString(telKirilma));
		props.setProperty("min_dakika", Integer.toString(minMinutes));
		props.setProperty("max_dakika", Integer.toString(maxMinutes));
		props.setProperty("yuzde_hafif", Integer.toString(hafif));
		props.setProperty("yuzde_orta", Integer.toString(orta));
		props.setProperty("yuzde_guclu", Integer.toString(guclu));
		props.setProperty("yuzde_buyuk", Integer.toString(buyuk));
		try (Writer w = Files.newBufferedWriter(path(), StandardCharsets.UTF_8)) {
			props.store(w, "Deprem modu ayarlari");
		} catch (IOException e) {
			DepremMod.LOGGER.warn("deprem.properties yazilamadi", e);
		}
	}

	private static int parse(String s, int def) {
		try {
			return Math.max(0, Integer.parseInt(s.trim()));
		} catch (RuntimeException e) {
			return def;
		}
	}
}
