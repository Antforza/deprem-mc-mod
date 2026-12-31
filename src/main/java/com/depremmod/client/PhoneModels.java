package com.depremmod.client;

import java.util.ArrayList;
import java.util.List;

/** Telefon modelleri. Cizimler basit, genel govde sekilleridir. */
public final class PhoneModels {
	public enum Style { HOME, FLAT, NOTCH, ISLAND, PUNCH, FLIP, FOLD, NOKIA }

	public record Model(String brand, String name, Style style) {}

	public static final String[] BRANDS = {"iPhone", "Samsung", "Redmi", "Nokia"};
	public static final List<Model> ALL = new ArrayList<>();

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

		add("Redmi", "Redmi ", Style.FLAT, "1,2,3,4,5,6,Note,Note 2,Note 3,Note 4,Note 5,Note 6 Pro");
		add("Redmi", "Redmi ", Style.PUNCH, "7,8,9,10,11 Prime,12,13,14C,15,Note 7,Note 7 Pro,Note 8,Note 8 Pro,"
				+ "Note 9,Note 9 Pro,Note 10,Note 10 Pro,Note 11,Note 11 Pro,Note 12,Note 12 Pro,Note 13,Note 13 Pro,"
				+ "Note 14,Note 14 Pro,Note 15,Note 15 Pro,Note 15 Pro+,Note 17,Note 17 Pro,Note 17 Pro Max,"
				+ "Note 18,Note 18 Pro,Note 18 Pro Max");

		ALL.add(new Model("Nokia", "Nokia 3310", Style.NOKIA));
	}

	private PhoneModels() {}

	/** Esya kimligi: "iPhone 18 Pro Max" -> "iphone_18_pro_max". */
	public static String slug(String name) {
		return name.toLowerCase(java.util.Locale.ROOT).replace("+", " plus")
				.replaceAll("[^a-z0-9]+", "_").replaceAll("^_|_$", "");
	}

	/**
	 * Arka kamera duzeni: 0 tek, 1 ikili, 2 kare uclu, 3 boydan cikinti, 4 alt alta uclu,
	 * 5 katlanan (flip), 6 yuvarlak, 7 yok, 8 ortada tek.
	 */
	public static int camera(Model m) {
		String n = m.name();
		if (m.style() == Style.NOKIA) return 7;
		if (m.style() == Style.FLIP) return 5;
		if (m.brand().equals("iPhone")) {
			if (n.contains("17 Pro") || n.contains("18 Pro") || n.endsWith("Air")) return 3;
			if (n.contains("Pro")) return 2;
			if (n.matches("iPhone (X|XS|XS Max|7 Plus|8 Plus|11|12 mini|12|13 mini|13|14|14 Plus|15|15 Plus|16|16 Plus|17|Duo)")) {
				return 1;
			}
			return 0;
		}
		if (m.brand().equals("Samsung")) {
			if (m.style() == Style.HOME || m.style() == Style.FLAT) return 8;
			return n.startsWith("Galaxy S20") || n.startsWith("Galaxy Note 20") ? 2 : 4;
		}
		if (m.style() == Style.FLAT) return 0;
		return n.matches("Redmi (Note )?([789]|10)( Pro)?") ? 4 : 6;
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
