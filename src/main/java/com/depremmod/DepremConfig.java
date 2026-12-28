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
	/** Tsunami boyutu/siddeti (7-12). 0 = deprem siddetine gore otomatik. */
	public static int tsunamiBoyut = 0;
	/** Telefon alarm ses duzeyi (0-100). */
	public static int telefonSesDuzeyi = 100;
	/** Telefon bildirim modu: 1 = Sohbet + Actionbar, 2 = Ekran Ortasi Buyuk Baslik (Title). */
	public static int telefonBildirim = 1;
	/** Telefon sesli/yazili uyari metni. */
	public static String telefonUyariMetni = "DEPREM UYARISI! Guvenli bir yere gecin!";
	/** Telefon uyarisinin kac kere tekrarlanacagi (1-20). */
	public static int telefonUyariTekrar = 1;
	/** Telefon uyari hizi (1x-10x). */
	public static int telefonHiz = 1;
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
			int tb = parse(props.getProperty("tsunami_boyut"), 0);
			tsunamiBoyut = (tb >= 7 && tb <= 12) ? tb : 0;
			telefonSesDuzeyi = Math.min(100, parse(props.getProperty("telefon_ses_duzeyi"), 100));
			int bild = parse(props.getProperty("telefon_bildirim"), 1);
			telefonBildirim = (bild == 2) ? 2 : 1;
			telefonUyariMetni = props.getProperty("telefon_uyari_metni", "DEPREM UYARISI! Guvenli bir yere gecin!");
			telefonUyariTekrar = Math.max(1, Math.min(20, parse(props.getProperty("telefon_uyari_tekrar"), 1)));
			telefonHiz = Math.max(1, Math.min(10, parse(props.getProperty("telefon_hiz"), 1)));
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
		props.setProperty("telefon_ses_duzeyi", Integer.toString(telefonSesDuzeyi));
		props.setProperty("telefon_bildirim", Integer.toString(telefonBildirim));
		props.setProperty("telefon_uyari_metni", telefonUyariMetni);
		props.setProperty("telefon_uyari_tekrar", Integer.toString(telefonUyariTekrar));
		props.setProperty("telefon_hiz", Integer.toString(telefonHiz));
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
