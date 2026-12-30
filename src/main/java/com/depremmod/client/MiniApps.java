package com.depremmod.client;

import com.depremmod.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.time.LocalDate;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Random;

/** Hafiza, Mayin, Zar, Piyano, Takvim, Sayac, Fener, Refleks, Tahmin. */
final class MiniApps {
	private static final int W = 140;
	private final PhoneScreen s;
	private final Random rng = new Random();

	private final int[] cards = new int[16];
	private final boolean[] solved = new boolean[16];
	private int first = -1;
	private int second = -1;
	private long hideAt;
	private int moves;

	private final boolean[] mine = new boolean[64];
	private final boolean[] open = new boolean[64];
	private final boolean[] flag = new boolean[64];
	private boolean flagMode;
	private boolean lost;

	private int die1 = 1;
	private int die2 = 6;
	private boolean torch;
	private int reflexState;
	private long reflexAt;
	private String reflexText = "Başla'ya bas";
	private int guess = 50;
	private int secret = 1;
	private int tries;
	private String guessText = "";
	private int counter;
	private int month;

	MiniApps(PhoneScreen screen) {
		this.s = screen;
	}

	void reset(String app) {
		switch (app) {
			case "Hafıza" -> {
				for (int i = 0; i < 16; i++) cards[i] = i / 2;
				for (int i = 15; i > 0; i--) {
					int j = rng.nextInt(i + 1);
					int t = cards[i];
					cards[i] = cards[j];
					cards[j] = t;
				}
				Arrays.fill(solved, false);
				first = second = -1;
				moves = 0;
			}
			case "Mayın" -> {
				Arrays.fill(mine, false);
				Arrays.fill(open, false);
				Arrays.fill(flag, false);
				for (int placed = 0; placed < 10; ) {
					int i = rng.nextInt(64);
					if (!mine[i]) {
						mine[i] = true;
						placed++;
					}
				}
				lost = false;
				flagMode = false;
			}
			case "Tahmin" -> {
				secret = 1 + rng.nextInt(100);
				guess = 50;
				tries = 0;
				guessText = "1-100 arası tuttum";
			}
			case "Refleks" -> {
				reflexState = 0;
				reflexText = "Başla'ya bas";
			}
			case "Fener" -> torch = false;
			case "Takvim" -> month = 0;
			default -> { }
		}
	}

	void draw(String app, GuiGraphicsExtractor g, int y) {
		if (!app.equals("Fener")) {
			s.center(g, app, W / 2, y, 0xFFFFFFFF);
		}
		switch (app) {
			case "Hafıza" -> memory(g, y);
			case "Mayın" -> mines(g, y);
			case "Zar" -> dice(g, y);
			case "Piyano" -> piano(g, y);
			case "Takvim" -> calendar(g, y);
			case "Sayaç" -> counter(g, y);
			case "Fener" -> torch(g, y);
			case "Refleks" -> reflex(g, y);
			case "Tahmin" -> guess(g, y);
			default -> { }
		}
	}

	private void memory(GuiGraphicsExtractor g, int y) {
		int[] colors = {0xFFE03030, 0xFF30B040, 0xFF3070E0, 0xFFFFD020, 0xFFE060B0, 0xFF30D0D0, 0xFFFF8020, 0xFFFFFFFF};
		if (second >= 0 && System.currentTimeMillis() > hideAt) {
			first = second = -1;
		}
		boolean done = true;
		for (int i = 0; i < 16; i++) {
			int idx = i;
			int x = 12 + (i % 4) * 29;
			int cy = y + 14 + (i / 4) * 29;
			boolean shown = solved[i] || i == first || i == second;
			s.button(g, x, cy, 27, 27, "", shown ? colors[cards[i]] : 0xFF2B3A55, () -> flip(idx));
			done &= solved[i];
		}
		s.center(g, done ? "Bitti! " + moves + " hamle" : "Hamle: " + moves, W / 2, y + 134, 0xFFFFFF55);
		s.button(g, 40, y + 148, 60, 16, "Yeni oyun", 0xFF2070E0, () -> reset("Hafıza"));
	}

	private void flip(int i) {
		if (solved[i] || i == first || second >= 0) {
			return;
		}
		if (first < 0) {
			first = i;
			return;
		}
		moves++;
		if (cards[first] == cards[i]) {
			solved[first] = solved[i] = true;
			first = -1;
		} else {
			second = i;
			hideAt = System.currentTimeMillis() + 700L;
		}
	}

	private int around(int i) {
		int n = 0;
		for (int dy = -1; dy <= 1; dy++) {
			for (int dx = -1; dx <= 1; dx++) {
				int x = i % 8 + dx;
				int y = i / 8 + dy;
				if (x >= 0 && x < 8 && y >= 0 && y < 8 && mine[y * 8 + x]) n++;
			}
		}
		return n;
	}

	private void reveal(int start) {
		ArrayDeque<Integer> todo = new ArrayDeque<>();
		todo.add(start);
		while (!todo.isEmpty()) {
			int i = todo.poll();
			if (open[i] || flag[i]) continue;
			open[i] = true;
			if (around(i) != 0) continue;
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int x = i % 8 + dx;
					int y = i / 8 + dy;
					if (x >= 0 && x < 8 && y >= 0 && y < 8 && !mine[y * 8 + x]) todo.add(y * 8 + x);
				}
			}
		}
	}

	private void mines(GuiGraphicsExtractor g, int y) {
		int opened = 0;
		for (boolean o : open) {
			if (o) opened++;
		}
		boolean won = !lost && opened == 54;
		for (int i = 0; i < 64; i++) {
			int idx = i;
			String label = lost && mine[i] ? "*" : flag[i] ? "F" : open[i] && around(i) > 0 ? Integer.toString(around(i)) : "";
			int back = lost && mine[i] ? 0xFFB02828 : open[i] ? 0xFF1A2744 : 0xFF6A7690;
			s.button(g, 10 + (i % 8) * 15, y + 12 + (i / 8) * 15, 14, 14, label, back, () -> {
				if (lost || won || open[idx]) return;
				if (flagMode) {
					flag[idx] = !flag[idx];
				} else if (!flag[idx]) {
					if (mine[idx]) lost = true;
					else reveal(idx);
				}
			});
		}
		s.center(g, lost ? "Patladın!" : won ? "Kazandın!" : "10 mayın", W / 2, y + 136, 0xFFFFFF55);
		s.button(g, 14, y + 150, 52, 16, flagMode ? "Bayrak" : "Aç", flagMode ? 0xFFC07820 : 0xFF2B3A55,
				() -> flagMode = !flagMode);
		s.button(g, 74, y + 150, 52, 16, "Yeni", 0xFF2070E0, () -> reset("Mayın"));
	}

	private void die(GuiGraphicsExtractor g, int x, int y, int value) {
		g.fill(x, y, x + 40, y + 40, 0xFFFFFFFF);
		boolean[] p = {value > 1, false, value > 3, value == 6, value % 2 == 1, value == 6, value > 3, false, value > 1};
		for (int i = 0; i < 9; i++) {
			if (p[i]) {
				int px = x + 6 + (i % 3) * 11;
				int py = y + 6 + (i / 3) * 11;
				g.fill(px, py, px + 6, py + 6, 0xFF111111);
			}
		}
	}

	private void dice(GuiGraphicsExtractor g, int y) {
		die(g, 22, y + 30, die1);
		die(g, 78, y + 30, die2);
		s.center(g, "Toplam: " + (die1 + die2), W / 2, y + 84, 0xFFFFFF55);
		s.button(g, 30, y + 104, 80, 20, "Zar at", 0xFF209050, () -> {
			die1 = 1 + rng.nextInt(6);
			die2 = 1 + rng.nextInt(6);
		});
	}

	private void piano(GuiGraphicsExtractor g, int y) {
		String[] names = {"Do", "Re", "Mi", "Fa", "So", "La", "Si", "Do"};
		float[] pitch = {1.0F, 1.122F, 1.26F, 1.335F, 1.498F, 1.682F, 1.888F, 2.0F};
		for (int i = 0; i < 8; i++) {
			float p = pitch[i];
			int x = 9 + i * 15;
			g.fill(x, y + 24, x + 14, y + 130, 0xFFF4F4F4);
			g.text(s.font(), names[i], x + 7 - s.font().width(names[i]) / 2, y + 116, 0xFF222222, false);
			s.hit(x, y + 24, 14, 106, () -> {
				Minecraft mc = Minecraft.getInstance();
				if (mc.player != null) mc.player.playSound(ModSounds.NOTA, 1.0F, p);
			});
		}
	}

	private void calendar(GuiGraphicsExtractor g, int y) {
		String[] months = {"Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül",
				"Ekim", "Kasım", "Aralık"};
		LocalDate today = LocalDate.now();
		LocalDate firstDay = today.withDayOfMonth(1).plusMonths(month);
		s.center(g, months[firstDay.getMonthValue() - 1] + " " + firstDay.getYear(), W / 2, y + 18, 0xFFFFFF55);
		String[] week = {"Pt", "Sa", "Ça", "Pe", "Cu", "Ct", "Pz"};
		for (int i = 0; i < 7; i++) {
			s.center(g, week[i], 19 + i * 17, y + 34, 0xFF9FB3D1);
		}
		int offset = firstDay.getDayOfWeek().getValue() - 1;
		for (int d = 1; d <= firstDay.lengthOfMonth(); d++) {
			int cell = offset + d - 1;
			int x = 19 + (cell % 7) * 17;
			int cy = y + 48 + (cell / 7) * 15;
			if (month == 0 && d == today.getDayOfMonth()) {
				g.fill(x - 8, cy - 3, x + 8, cy + 11, 0xFFD03030);
			}
			s.center(g, Integer.toString(d), x, cy, 0xFFFFFFFF);
		}
		s.button(g, 16, y + 146, 30, 16, "<", 0xFF2B3A55, () -> month--);
		s.button(g, W - 46, y + 146, 30, 16, ">", 0xFF2B3A55, () -> month++);
	}

	private void counter(GuiGraphicsExtractor g, int y) {
		g.fill(20, y + 24, W - 20, y + 60, 0xFF000000);
		s.center(g, Integer.toString(counter), W / 2, y + 38, 0xFF55FF55);
		s.button(g, 20, y + 70, 100, 36, "+1", 0xFF209050, () -> counter++);
		s.button(g, 20, y + 112, 46, 18, "-1", 0xFF2B3A55, () -> counter--);
		s.button(g, 74, y + 112, 46, 18, "Sıfırla", 0xFF602030, () -> counter = 0);
	}

	private void torch(GuiGraphicsExtractor g, int y) {
		if (torch) {
			g.fill(6, y - 2, W - 6, y + 168, 0xFFFFFFFF);
		}
		s.button(g, 40, y + 74, 60, 30, torch ? "Kapat" : "Aç", torch ? 0xFF606060 : 0xFFC0A020, () -> torch = !torch);
	}

	private void reflex(GuiGraphicsExtractor g, int y) {
		long now = System.currentTimeMillis();
		if (reflexState == 1 && now >= reflexAt) {
			reflexState = 2;
			reflexAt = now;
		}
		int back = reflexState == 2 ? 0xFF20C040 : reflexState == 1 ? 0xFFC02020 : 0xFF2B3A55;
		String label = reflexState == 2 ? "BAS!" : reflexState == 1 ? "Bekle..." : "Başla";
		s.button(g, 16, y + 24, W - 32, 90, label, back, () -> {
			long t = System.currentTimeMillis();
			if (reflexState == 0) {
				reflexState = 1;
				reflexAt = t + 1200 + rng.nextInt(3000);
				reflexText = "Yeşili bekle";
			} else if (reflexState == 1) {
				reflexState = 0;
				reflexText = "Erken bastın!";
			} else {
				reflexState = 0;
				reflexText = (t - reflexAt) + " ms";
			}
		});
		s.center(g, reflexText, W / 2, y + 128, 0xFFFFFF55);
	}

	private void guess(GuiGraphicsExtractor g, int y) {
		s.center(g, guessText, W / 2, y + 20, 0xFF9FB3D1);
		s.center(g, Integer.toString(guess), W / 2, y + 44, 0xFFFFFF55);
		int[] steps = {-10, -1, 1, 10};
		for (int i = 0; i < 4; i++) {
			int step = steps[i];
			s.button(g, 12 + i * 29, y + 62, 27, 18, (step > 0 ? "+" : "") + step, 0xFF2B3A55,
					() -> guess = Math.max(1, Math.min(100, guess + step)));
		}
		s.button(g, 30, y + 90, 80, 20, "Tahmin et", 0xFF209050, () -> {
			tries++;
			guessText = guess == secret ? "Bildin! " + tries + " deneme" : guess < secret ? "Daha büyük" : "Daha küçük";
		});
		s.button(g, 40, y + 118, 60, 16, "Yeni", 0xFF2070E0, () -> reset("Tahmin"));
	}
}
