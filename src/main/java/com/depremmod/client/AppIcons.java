package com.depremmod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.LinkedHashMap;
import java.util.Map;

/** Uygulama resimleri (8x8 piksel, ozgun cizimler) ve magaza bilgileri. */
public final class AppIcons {
	public record App(int back, int ink, String art, String kind, String about) {}

	public static final Map<String, App> ALL = new LinkedHashMap<>();

	private static void add(String name, int back, int ink, String art, String kind, String about) {
		ALL.put(name, new App(back, ink, art, kind, about));
	}

	static {
		// Deprem, Kamera, Galeri, Kilif de magazadan indirilir; Ayarlar ve Magaza hazir gelir
		add("Deprem", 0xFFD03030, 0xFFFFFFFF, "......../...#..../...#..../#.#.#.../####.#.#/.#...###/......#./........", "Araç", "Son depremleri gör.");
		add("Kamera", 0xFF505860, 0xFFFFFFFF, "......../..###.../########/###..###/##.##.##/###..###/########/........", "Araç", "Fotoğraf çek.");
		add("Galeri", 0xFFC07820, 0xFFFFFFFF, "########/#....#.#/#....#.#/#..#...#/#.###..#/#####.##/########/########", "Araç", "Fotoğraflarına bak.");
		add("Ayarlar", 0xFF607090, 0xFFFFFFFF, "...##.../.######./.##..##./###..###/###..###/.##..##./.######./...##...", "", "");
		add("Mağaza", 0xFF2070E0, 0xFFFFFFFF, "..####../..#..#../########/##....##/##.##.##/##....##/########/########", "", "");
				// Magazadan yuklenenler
		add("Yılan", 0xFF1E7A34, 0xFFC8FF9A, "......../.#####../.#...#../.....#../..####../..#...../..#####./......#.", "Oyun", "Yem topla, kendine çarpma.");
		add("XOX", 0xFF30506E, 0xFFFFFFFF, "#.#..##./.#..#..#/#.#..##./......../.##..#.#/#..#..#./.##..#.#/........", "Oyun", "Üç tane yan yana diz.");
		add("Hafıza", 0xFF7A3FB0, 0xFFFFE070, "###..###/###..###/###..###/......../###..###/#.#..#.#/###..###/........", "Oyun", "Aynı kartları eşleştir.");
		add("Mayın", 0xFF6A6A72, 0xFF111111, "...#..../.#.#.#../..###.../#######./..###.../.#.#.#../...#..../........", "Oyun", "Mayınlara basmadan aç.");
		add("Zar", 0xFFB02828, 0xFFFFFFFF, "########/#......#/#.#..#.#/#......#/#......#/#.#..#.#/#......#/########", "Oyun", "İki zar at.");
		add("Refleks", 0xFF0F8A7A, 0xFFFFFF60, "....##../...##.../..##..../.#####../...##.../..##..../.##...../........", "Oyun", "Yeşil olunca hemen bas.");
		add("Tahmin", 0xFFD07018, 0xFFFFFFFF, "..####../.##..##./.....##./....##../...##.../...##.../......../...##...", "Oyun", "Tuttuğum sayıyı bul.");
		add("Paint", 0xFFE0E0E8, 0xFFD03080, "......##/.....###/....###./...###../..###.../.##...../###...../##......", "Araç", "Çiz, kılıf yap.");
		add("Hesap", 0xFF2A2A30, 0xFFFFA020, "......../..##..../.####.../..##..../......../.####.../......../.####...", "Araç", "Dört işlem.");
		add("Saat", 0xFF101018, 0xFFFFFFFF, "..####../.#.#..#./#..#...#/#..###.#/#......#/#......#/.#....#./..####..", "Araç", "Saat ve kronometre.");
		add("Pusula", 0xFF1B4A8A, 0xFFFF6060, "...##.../...##.../..####../..####../..#..#../..#..#../...##.../...##...", "Araç", "Yön ve koordinat.");
		add("Notlar", 0xFFF0C830, 0xFF5A4200, "......../.######./......../.######./......../.####.../......../........", "Araç", "Not yaz, kaydet.");
		add("Hava", 0xFF3A9AE0, 0xFFFFFFFF, "......../...##.../..####../.######./########/########/......../.#..#..#", "Araç", "Oyundaki hava durumu.");
		add("Piyano", 0xFF202028, 0xFFFFFFFF, "########/#.#..#.#/#.#..#.#/#.#..#.#/#.#..#.#/#..##..#/#..##..#/########", "Araç", "Sekiz notalı piyano.");
		add("Takvim", 0xFFD84040, 0xFFFFFFFF, ".#....#./########/########/#.#.#.##/########/#.#.#.##/########/........", "Araç", "Aylık takvim.");
		add("Sayaç", 0xFF356A2A, 0xFFFFFFFF, "...##.../...##.../.######./.######./...##.../...##.../......../.######.", "Araç", "Say, sıfırla.");
		add("Fener", 0xFF303038, 0xFFFFF080, ".######./.######./..####../...##.../...##.../...##.../...##.../...##...", "Araç", "Ekranı bembeyaz yapar.");
	}

	static {
		Arcade.register();
	}

	static void extra(String name, int back, int ink, String art, String kind, String about) {
		ALL.put(name, new App(back, ink, art, kind, about));
	}

	private AppIcons() {}

	/** size x size boyutunda, koseleri yuvarlatilmis simge. */
	public static void draw(GuiGraphicsExtractor g, String name, int x, int y, int size) {
		App a = ALL.get(name);
		if (a == null) {
			return;
		}
		g.fill(x + 2, y, x + size - 2, y + size, a.back());
		g.fill(x, y + 2, x + size, y + size - 2, a.back());
		g.fill(x + 1, y + 1, x + size - 1, y + size - 1, a.back());
		int cell = Math.max(1, (size - 6) / 8);
		int ox = x + (size - cell * 8) / 2;
		int oy = y + (size - cell * 8) / 2;
		String[] rows = a.art().split("/");
		for (int r = 0; r < 8 && r < rows.length; r++) {
			for (int c = 0; c < 8 && c < rows[r].length(); c++) {
				if (rows[r].charAt(c) == '#') {
					g.fill(ox + c * cell, oy + r * cell, ox + (c + 1) * cell, oy + (r + 1) * cell, a.ink());
				}
			}
		}
	}
}
