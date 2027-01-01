package com.depremmod.client;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.List;

/** Telefon modelleri. Cizimler basit, genel govde sekilleridir. */
public final class PhoneModels {
	public enum Style { HOME, FLAT, NOTCH, ISLAND, PUNCH, FLIP, FOLD, NOKIA, KEYS, DROP }

	public record Model(String brand, String name, Style style) {}

	public static final String[] BRANDS = {"iPhone", "Samsung", "Redmi", "Nokia"};
	public static final List<Model> ALL = new ArrayList<>();

	/** Redmi Note serisi: model | ekran tipi | kamera duzeni | renkler (yaklasik). */
	private static final String[] NOTES = {
			"Note|KEYS|8|Siyah,Beyaz",
			"Note 2|KEYS|8|Beyaz,Gri,Mavi,Sarı,Pembe",
			"Note 3|KEYS|8|Altın,Gümüş,Gri",
			"Note 4|KEYS|8|Altın,Gri,Siyah,Gümüş",
			"Note 5|KEYS|0|Siyah,Altın,Mavi,Roze Altın",
			"Note 5 Pro|FLAT|1|Siyah,Altın,Roze Altın,Mavi,Kırmızı",
			"Note 6 Pro|NOTCH|1|Siyah,Mavi,Roze Altın,Kırmızı",
			"Note 7|DROP|1|Siyah,Mavi,Kırmızı",
			"Note 7 Pro|DROP|1|Siyah,Mavi,Kırmızı",
			"Note 8|DROP|10|Siyah,Mavi,Beyaz",
			"Note 8 Pro|DROP|10|Gri,Beyaz,Yeşil,Mavi",
			"Note 9|PUNCH|10|Gri,Yeşil,Beyaz",
			"Note 9S|PUNCH|10|Gri,Mavi,Beyaz",
			"Note 9 Pro|PUNCH|10|Gri,Yeşil,Beyaz",
			"Note 10|PUNCH|10|Gri,Beyaz,Yeşil",
			"Note 10S|PUNCH|10|Gri,Mavi,Beyaz",
			"Note 10 Pro|PUNCH|10|Gri,Buz Mavisi,Bronz",
			"Note 11|PUNCH|10|Gri,Mavi,Gök Mavisi",
			"Note 11S|PUNCH|10|Gri,Mavi,Beyaz",
			"Note 11 Pro|PUNCH|10|Gri,Beyaz,Gök Mavisi",
			"Note 11 Pro+|PUNCH|2|Gri,Yeşil,Mavi",
			"Note 12|PUNCH|2|Gri,Buz Mavisi,Nane",
			"Note 12 Pro|PUNCH|2|Siyah,Beyaz,Mavi",
			"Note 12 Pro+|PUNCH|2|Siyah,Beyaz,Mavi",
			"Note 13|PUNCH|2|Siyah,Nane,Beyaz",
			"Note 13 Pro|PUNCH|2|Siyah,Mor,Yeşil",
			"Note 13 Pro+|PUNCH|2|Siyah,Mor,Beyaz",
			"Note 14|PUNCH|2|Siyah,Yeşil,Mor",
			"Note 14 Pro|PUNCH|2|Siyah,Mavi,Yeşil",
			"Note 14 Pro+|PUNCH|2|Siyah,Mavi,Mor",
			"Note 15|PUNCH|1|Siyah,Buz Mavisi,Mor",
			"Note 15 Pro|PUNCH|1|Siyah,Mavi,Gri",
			"Note 15 Pro+|PUNCH|1|Siyah,Mavi,Turkuaz",
			"Note 17|PUNCH|1|Siyah,Beyaz,Mavi",
			"Note 17 Pro|PUNCH|1|Siyah,Mavi,Mor",
			"Note 17 Pro Max|PUNCH|1|Siyah,Mavi,Turuncu",
			"Note 18|PUNCH|1|Beyaz,Mavi",
			"Note 18 Pro|PUNCH|1|Siyah,Beyaz,Mavi",
			"Note 18 Pro Max|PUNCH|1|Siyah,Kırmızı,Mavi,Turuncu"
	};

	private static void add(String brand, String prefix, Style style, String names) {
		for (String n : names.split(",")) {
			ALL.add(new Model(brand, (prefix + n).trim(), style));
		}
	}

	static {
		ALL.add(new Model("iPhone", "iPhone", Style.HOME));
		add("iPhone", "iPhone ", Style.HOME, "3G,3GS,4,4s,5,5c,5s,SE,6,6 Plus,6s,6s Plus,7,7 Plus,8,8 Plus,SE 2,SE 3");
		add("iPhone", "iPhone ", Style.NOTCH, "X,XR,XS,XS Max,11,11 Pro,11 Pro Max,12 mini,12,12 Pro,12 Pro Max,"
				+ "13 mini,13,13 Pro,13 Pro Max,14,14 Plus,16e,17e");
		add("iPhone", "iPhone ", Style.ISLAND, "14 Pro,14 Pro Max,15,15 Plus,15 Pro,15 Pro Max,16,16 Plus,16 Pro,"
				+ "16 Pro Max,17,Air,17 Pro,17 Pro Max,18 Pro,18 Pro Max");
		add("iPhone", "iPhone ", Style.FOLD, "Duo");

		add("Samsung", "Galaxy ", Style.HOME, "S,S2,S3,S4,S5,S6,S6 Edge,S7,S7 Edge,Note,Note II,Note 3,Note 4,Note 5");
		add("Samsung", "Galaxy ", Style.FLAT, "S8,S8+,S9,S9+,Note 7,Note 8,Note 9");
		add("Samsung", "Galaxy ", Style.PUNCH, "S10e,S10,S10+,Note 10,Note 10+,S20,S20+,S20 Ultra,S20 FE,"
				+ "Note 20,Note 20 Ultra,S21,S21+,S21 Ultra,S21 FE,S22,S22+,S22 Ultra,S23,S23+,S23 Ultra,S23 FE,"
				+ "S24,S24+,S24 Ultra,S24 FE,S25,S25+,S25 Edge,S25 Ultra,S25 FE,S26,S26+,S26 Ultra");
		add("Samsung", "Galaxy A", Style.PUNCH, "10,20,30,50,70,11,21,31,51,71,12,22,32,52,72,13,23,33,53,73,"
				+ "14,24,34,54,15,25,35,55,16,26,36,56,17,37,57");
		add("Samsung", "Galaxy ", Style.FLIP, "Z Flip,Z Flip 5G,Z Flip3,Z Flip4,Z Flip5,Z Flip6,Z Flip7,Z Flip7 FE,Z Flip8");
		add("Samsung", "Galaxy ", Style.FOLD, "Z Fold,Z Fold2,Z Fold3,Z Fold4,Z Fold5,Z Fold6,Z Fold7,Z TriFold,Z Fold8,Z Fold8 Ultra");

		add("Redmi", "Redmi ", Style.FLAT, "1,2,3,4,5,6");
		add("Redmi", "Redmi ", Style.PUNCH, "7,8,9,10,11 Prime,12,13,14C,15");

		add("Redmi", "Redmi ", Style.PUNCH, "9C,10C,12C,13C,13C 5G,15C,15C 5G,17C");

		for (String row : NOTES) {
			String[] f = row.split("\\|");
			ALL.add(new Model("Redmi", "Redmi " + f[0], Style.valueOf(f[1])));
		}

		ALL.add(new Model("Nokia", "Nokia 3310", Style.NOKIA));
	}

	/** Magazada satilan bir renk: her biri ayri esya. */
	public record Variant(Model model, String color, int rgb, String id) {
		public String name() {
			return model.name() + " " + color;
		}
	}

	public static final List<Variant> VARIANTS = new ArrayList<>();
	private static final Map<String, Integer> PALETTE = new HashMap<>();
	private static final Map<String, String> COLORS = new HashMap<>();

	private static void colors(String models, String list) {
		for (String m : models.split(";")) {
			COLORS.put(m, list);
		}
	}

	static {
		for (String entry : new String[] {
			"Siyah=1C1C1E",
			"Beyaz=F2F2F0",
			"Gümüş=D9DBDE",
			"Altın=E6C9A0",
			"Roze Altın=E8BFB5",
			"Uzay Grisi=5E5E63",
			"Grafit=4B4B4F",
			"Gri=8A8790",
			"Yeşil=5E8C6A",
			"Mavi=3E6FB0",
			"Lacivert=27314F",
			"Kırmızı=B01E28",
			"Sarı=F5D860",
			"Mor=7E6BA8",
			"Pembe=F2B6C2",
			"Turuncu=E8742C",
			"Mercan=F2735A",
			"Gece Yarısı=1B1F2A",
			"Yıldız Işığı=F3EEE4",
			"Bordo=6A1F2E",
			"Buzul Mavisi=B9D3E0",
			"Gök Mavisi=A9CBE8",
			"Lavanta=B9A9D9",
			"Adaçayı=A9BCA0",
			"Sis Mavisi=A7BBD6",
			"Doğal Titanyum=9A948A",
			"Mavi Titanyum=3D4654",
			"Beyaz Titanyum=E8E5DF",
			"Siyah Titanyum=3A3A3D",
			"Çöl Titanyum=C3A88F",
			"Krem=EDE3CC",
			"Nane=BEE3D0",
			"Fıstık=C3D69B",
			"Turkuaz=8FD0CE",
			"Lila=C9B6E4",
			"Gece Yeşili=4E5851",
			"Pasifik Mavisi=2D5C73",
			"Sierra Mavisi=9BB5CE",
			"Köknar Yeşili=576856",
			"Uzay Siyahı=35333A",
			"Derin Mor=594F63",
			"Deniz Yeşili=B0D4D2",
			"Ultramarin=8E9FEA",
			"Açık Altın=F0E2C4",
			"Bakır=B87B5E",
			"Bronz=C9A18C",
			"Kobalt Moru=5A4E8C",
			"Mor Gölge=4F4466",
			"Yeşil Gölge=44564A",
			"Gece Mavisi=1F2A48",
			"Yıldız Beyazı=F4F1EA",
			"Buz Mavisi=C4D8EA",
			"Bej=D8CBB3"}) {
			String[] kv = entry.split("=");
			PALETTE.put(kv[0], Integer.parseInt(kv[1], 16));
		}
		colors("iPhone", "Gümüş");
		colors("iPhone 3G;iPhone 3GS;iPhone 4;iPhone 4s;iPhone 5", "Siyah,Beyaz");
		colors("iPhone 5c", "Beyaz,Pembe,Sarı,Mavi,Yeşil");
		colors("iPhone 5s;iPhone 6;iPhone 6 Plus", "Uzay Grisi,Gümüş,Altın");
		colors("iPhone SE;iPhone 6s;iPhone 6s Plus", "Uzay Grisi,Gümüş,Altın,Roze Altın");
		colors("iPhone 7;iPhone 7 Plus", "Siyah,Gümüş,Altın,Roze Altın,Kırmızı");
		colors("iPhone 8;iPhone 8 Plus", "Uzay Grisi,Gümüş,Altın,Kırmızı");
		colors("iPhone SE 2", "Siyah,Beyaz,Kırmızı");
		colors("iPhone SE 3", "Gece Yarısı,Yıldız Işığı,Kırmızı");
		colors("iPhone X", "Uzay Grisi,Gümüş");
		colors("iPhone XR", "Siyah,Beyaz,Mavi,Sarı,Mercan,Kırmızı");
		colors("iPhone XS;iPhone XS Max", "Uzay Grisi,Gümüş,Altın");
		colors("iPhone 11", "Siyah,Beyaz,Yeşil,Sarı,Mor,Kırmızı");
		colors("iPhone 11 Pro;iPhone 11 Pro Max", "Uzay Grisi,Gümüş,Altın,Gece Yeşili");
		colors("iPhone 12 mini;iPhone 12", "Siyah,Beyaz,Mavi,Yeşil,Mor,Kırmızı");
		colors("iPhone 12 Pro;iPhone 12 Pro Max", "Grafit,Gümüş,Altın,Pasifik Mavisi");
		colors("iPhone 13 mini;iPhone 13", "Gece Yarısı,Yıldız Işığı,Mavi,Pembe,Yeşil,Kırmızı");
		colors("iPhone 13 Pro;iPhone 13 Pro Max", "Grafit,Gümüş,Altın,Sierra Mavisi,Köknar Yeşili");
		colors("iPhone 14;iPhone 14 Plus", "Gece Yarısı,Yıldız Işığı,Mavi,Mor,Sarı,Kırmızı");
		colors("iPhone 16e", "Siyah,Beyaz");
		colors("iPhone 17e", "Siyah,Beyaz,Pembe");
		colors("iPhone 14 Pro;iPhone 14 Pro Max", "Uzay Siyahı,Gümüş,Altın,Derin Mor");
		colors("iPhone 15;iPhone 15 Plus", "Siyah,Mavi,Yeşil,Sarı,Pembe");
		colors("iPhone 15 Pro;iPhone 15 Pro Max", "Doğal Titanyum,Mavi Titanyum,Beyaz Titanyum,Siyah Titanyum");
		colors("iPhone 16;iPhone 16 Plus", "Siyah,Beyaz,Pembe,Deniz Yeşili,Ultramarin");
		colors("iPhone 16 Pro;iPhone 16 Pro Max", "Siyah Titanyum,Beyaz Titanyum,Doğal Titanyum,Çöl Titanyum");
		colors("iPhone 17", "Siyah,Beyaz,Sis Mavisi,Adaçayı,Lavanta");
		colors("iPhone Air", "Gök Mavisi,Açık Altın,Beyaz,Uzay Siyahı");
		colors("iPhone 17 Pro;iPhone 17 Pro Max", "Gümüş,Turuncu,Lacivert");
		colors("iPhone 18 Pro;iPhone 18 Pro Max", "Siyah,Gümüş,Buzul Mavisi,Bordo");
		colors("iPhone Duo", "Yıldız Beyazı,Gece Mavisi");
		colors("Galaxy S;Galaxy S2;Galaxy Note;Galaxy Note II", "Siyah,Beyaz");
		colors("Galaxy S3;Galaxy S4", "Beyaz,Siyah,Mavi");
		colors("Galaxy S5;Galaxy S6;Galaxy S6 Edge", "Siyah,Beyaz,Altın,Mavi");
		colors("Galaxy S7;Galaxy S7 Edge", "Siyah,Gümüş,Altın,Beyaz");
		colors("Galaxy Note 3;Galaxy Note 4;Galaxy Note 5", "Siyah,Beyaz,Altın");
		colors("Galaxy S8;Galaxy S8+", "Siyah,Gri,Gümüş,Mavi");
		colors("Galaxy S9;Galaxy S9+", "Siyah,Lila,Mavi,Altın");
		colors("Galaxy Note 7", "Siyah,Mavi,Gümüş");
		colors("Galaxy Note 8", "Siyah,Altın,Mavi,Gri");
		colors("Galaxy Note 9", "Siyah,Mavi,Lavanta,Bakır");
		colors("Galaxy S10e;Galaxy S10;Galaxy S10+", "Siyah,Beyaz,Yeşil,Mavi");
		colors("Galaxy Note 10;Galaxy Note 10+", "Siyah,Beyaz,Gümüş");
		colors("Galaxy S20;Galaxy S20+", "Gri,Mavi,Pembe");
		colors("Galaxy S20 Ultra", "Siyah,Gri");
		colors("Galaxy S20 FE", "Lacivert,Lavanta,Nane,Kırmızı,Turuncu,Beyaz");
		colors("Galaxy Note 20", "Bronz,Gri,Yeşil");
		colors("Galaxy Note 20 Ultra", "Bronz,Siyah,Beyaz");
		colors("Galaxy S21;Galaxy S21+", "Siyah,Beyaz,Mor,Gri");
		colors("Galaxy S21 Ultra", "Siyah,Gümüş");
		colors("Galaxy S21 FE", "Grafit,Beyaz,Yeşil,Lavanta");
		colors("Galaxy S22;Galaxy S22+", "Siyah,Beyaz,Yeşil,Pembe");
		colors("Galaxy S22 Ultra", "Siyah,Beyaz,Yeşil,Bordo");
		colors("Galaxy S23;Galaxy S23+;Galaxy S23 Ultra", "Siyah,Krem,Yeşil,Lavanta");
		colors("Galaxy S23 FE", "Grafit,Krem,Nane,Mor");
		colors("Galaxy S24;Galaxy S24+", "Siyah,Gri,Mor,Sarı");
		colors("Galaxy S24 Ultra", "Siyah Titanyum,Gri,Mor,Sarı");
		colors("Galaxy S24 FE", "Grafit,Gri,Mavi,Nane,Sarı");
		colors("Galaxy S25;Galaxy S25+", "Lacivert,Buz Mavisi,Nane,Gümüş");
		colors("Galaxy S25 Ultra", "Siyah Titanyum,Gri,Beyaz,Mavi");
		colors("Galaxy S25 Edge", "Siyah,Gümüş,Buz Mavisi");
		colors("Galaxy S25 FE", "Lacivert,Buz Mavisi,Siyah,Beyaz");
		colors("Galaxy S26;Galaxy S26+;Galaxy S26 Ultra", "Siyah,Beyaz,Kobalt Moru,Gök Mavisi");
		colors("Galaxy Z Flip", "Mor,Siyah,Altın");
		colors("Galaxy Z Flip 5G", "Gri,Bronz");
		colors("Galaxy Z Flip3", "Krem,Yeşil,Lavanta,Siyah");
		colors("Galaxy Z Flip4", "Grafit,Mor,Roze Altın,Mavi");
		colors("Galaxy Z Flip5", "Nane,Grafit,Krem,Lavanta");
		colors("Galaxy Z Flip6", "Mavi,Sarı,Gümüş,Nane");
		colors("Galaxy Z Flip7", "Siyah,Mavi,Mercan,Nane");
		colors("Galaxy Z Flip7 FE", "Siyah,Beyaz");
		colors("Galaxy Z Flip8", "Grafit,Krem,Pembe,Nane");
		colors("Galaxy Z Fold", "Siyah,Gümüş");
		colors("Galaxy Z Fold2", "Bronz,Siyah");
		colors("Galaxy Z Fold3", "Siyah,Yeşil,Gümüş");
		colors("Galaxy Z Fold4", "Gri,Siyah,Bej");
		colors("Galaxy Z Fold5", "Buz Mavisi,Siyah,Krem");
		colors("Galaxy Z Fold6", "Gümüş,Pembe,Lacivert");
		colors("Galaxy Z Fold7", "Mavi,Gümüş,Siyah,Nane");
		colors("Galaxy Z TriFold", "Siyah");
		colors("Galaxy Z Fold8", "Grafit,Krem,Lavanta,Fıstık");
		colors("Galaxy Z Fold8 Ultra", "Grafit,Krem,Mor Gölge,Yeşil Gölge");
		colors("Nokia 3310", "Lacivert,Gri,Kırmızı,Sarı");
		colors("Redmi 9C", "Gri,Turuncu,Mavi");
		colors("Redmi 10C", "Grafit,Mavi,Nane");
		colors("Redmi 12C", "Grafit,Mavi,Nane,Lavanta");
		colors("Redmi 13C", "Siyah,Lacivert,Beyaz,Yeşil");
		colors("Redmi 13C 5G", "Siyah,Yeşil,Gümüş");
		colors("Redmi 14C", "Siyah,Adaçayı,Mor,Mavi");
		colors("Redmi 15C", "Siyah,Nane,Mavi,Turuncu");
		colors("Redmi 15C 5G", "Siyah,Mor,Mavi");
		colors("Redmi 17C", "Siyah,Kırmızı,Gök Mavisi");
		for (String row : NOTES) {
			String[] f = row.split("\\|");
			colors("Redmi " + f[0], f[3]);
		}
		for (Model m : ALL) {
			// Galaxy A ve Redmi: piyasadaki yaygin renkler (yaklasik)
			String fallback = m.name().startsWith("Galaxy A") ? "Siyah,Beyaz,Mavi,Lila"
					: m.style() == Style.FLAT ? "Gri,Altın,Gümüş" : "Siyah,Beyaz,Mavi,Yeşil";
			String[] list = COLORS.getOrDefault(m.name(), fallback).split(",");
			for (int i = 0; i < list.length; i++) {
				// Ilk renk eski esya kimligini korur
				String id = slug(m.name()) + (i == 0 ? "" : "_" + slug(list[i]));
				VARIANTS.add(new Variant(m, list[i], PALETTE.get(list[i]), id));
			}
		}
	}

	/** Kilif cesitleri: {kimlik, ad}. */
	public static final String[][] CASES = {
			{"seffaf", "Şeffaf"}, {"siyah", "Siyah Silikon"}, {"pembe", "Pembe Silikon"}, {"deri", "Deri"},
			{"karbon", "Karbon"}, {"zirhli", "Zırhlı"}, {"bjk", "Siyah Beyaz"}, {"gs", "Sarı Kırmızı"},
			{"fb", "Sarı Lacivert"}, {"ts", "Bordo Mavi"}};

	private PhoneModels() {}

	public static Variant variant(String id) {
		for (Variant v : VARIANTS) {
			if (v.id().equals(id)) {
				return v;
			}
		}
		return id.equals("iphone_18_pro_max") ? VARIANTS.get(0) : variant("iphone_18_pro_max");
	}

	/** Esya kimligi: "iPhone 18 Pro Max" -> "iphone_18_pro_max". */
	public static String slug(String name) {
		return name.replace('İ', 'i').replace('I', 'i').toLowerCase(java.util.Locale.ROOT)
				.replace('ı', 'i').replace('ş', 's').replace('ğ', 'g').replace('ç', 'c').replace('ü', 'u').replace('ö', 'o')
				.replace("+", " plus")
				.replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
	}

	/**
	 * Arka kamera duzeni: 0 tek, 1 ikili, 2 kare uclu, 3 boydan cikinti, 4 alt alta uclu,
	 * 5 katlanan (flip), 6 yuvarlak, 7 yok, 8 ortada tek, 9 ince cikintida tek, 10 kare dortlu, 11 capraz ikili.
	 */
	public static int camera(Model m) {
		String n = m.name();
		if (m.style() == Style.NOKIA) return 7;
		if (m.style() == Style.FLIP) return 5;
		if (m.brand().equals("iPhone")) {
			if (n.endsWith("Air")) return 9;
			if (n.contains("17 Pro") || n.contains("18 Pro")) return 3;
			if (n.contains("Pro")) return 2;
			if (n.matches("iPhone (13 mini|13|14|14 Plus|15|15 Plus)")) {
				return 11;   // capraz ikili
			}
			if (n.matches("iPhone (X|XS|XS Max|7 Plus|8 Plus|11|12 mini|12|16|16 Plus|17|Duo)")) {
				return 1;
			}
			return 0;
		}
		if (m.brand().equals("Samsung")) {
			if (m.style() == Style.HOME || m.style() == Style.FLAT) return 8;
			return n.startsWith("Galaxy S20") || n.startsWith("Galaxy Note 20") ? 2 : 4;
		}
		for (String row : NOTES) {
			String[] f = row.split("\\|");
			if (n.equals("Redmi " + f[0])) return Integer.parseInt(f[2]);
		}
		if (m.style() == Style.FLAT) return 0;
		return n.matches("Redmi ([789]|10)") ? 4 : 6;
	}

	public static Model byName(String name) {
		for (Model m : ALL) {
			if (m.name().equals(name)) {
				return m;
			}
		}
		return byName("iPhone 18 Pro Max");
	}
}
