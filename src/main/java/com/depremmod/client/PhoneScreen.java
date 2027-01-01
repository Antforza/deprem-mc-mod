package com.depremmod.client;

import com.depremmod.DepremConfig;
import com.depremmod.EarthquakeManager;
import com.depremmod.QuakeMath;
import com.depremmod.client.PhoneModels.Model;
import com.depremmod.client.PhoneModels.Style;
import com.depremmod.net.DepremStartPayload;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

/** Telefon: kilit ekrani, uygulamalar, magaza, kilif, Paint, Nokia 3310. */
public class PhoneScreen extends Screen {
	public enum Page {
		WELCOME, LOCK, PIN, SETPIN, HOME, QUAKE, SETTINGS, CAMERA, GALLERY, STORE, PAINT,
		PREVIEW, SNAKE, CALC, CLOCK, COMPASS, NOTES, XOX, WEATHER, NOKIA, MINI, BACK
	}

	private record Hit(int x, int y, int w, int h, Runnable action) {}

	// Telefonun mantiksal boyutu; ekrana gore olceklenir
	private static final int W = 140;
	private static final int H = 252;
	private static final int[] PALETTE = {
			0xFF000000, 0xFFFFFFFF, 0xFFE02020, 0xFFFF9010, 0xFFFFE020, 0xFF20B040,
			0xFF2070E0, 0xFF101A60, 0xFF7A1030, 0xFFE060B0, 0xFF808080, 0xFF704020};

	private static int cameraDelay = 0;

	private Page page;
	private final List<Hit> hits = new ArrayList<>();
	private float scale = 1f;
	private float ox;
	private float oy;

	private String entry = "";
	private String message = "";
	private int listPage = 0;
	private int homePage = 0;
	private final Model model;
	/** Telefonun govde rengi. */
	private final int rgb;
	/** Esya katli mi (Flip: kapak ekrani, Fold: dar ekran). */
	private final boolean folded;
	private final boolean broken;
	private final MiniApps mini = new MiniApps(this);
	private final Arcade arcade = new Arcade(this);
	private String miniApp = "";
	private String splashApp = "";
	private long splashUntil;
	private int storeTab = 1;
	private Page beforeBack = Page.HOME;
	private String storeDetail;
	private String query = "";
	/** Indirilenler: uygulama -> baslama zamani. */
	private static final Map<String, Long> INSTALLING = new HashMap<>();
	private static PhoneModels.Variant lastModel;
	private static boolean lastFolded;
	private int color = 0;
	private int photoIndex = 0;
	private Pic shown;
	private Path shownPath;
	private Pic dropped;
	private SnakeGame snake;
	private boolean nokiaSnake;
	private String calc = "0";
	private double calcStored;
	private char calcOp = 0;
	private boolean calcFresh = true;
	private long stopwatchStart = 0;
	private long stopwatchStop = 0;
	private final int[] xox = new int[9];
	private String xoxResult = "";

	private PhoneScreen(PhoneModels.Variant variant, boolean broken, boolean folded, Page start) {
		super(Component.literal("Telefon"));
		this.model = variant.model();
		this.rgb = 0xFF000000 | variant.rgb();
		this.broken = broken;
		lastModel = variant;
		this.folded = folded;
		if (start != null) {
			page = start;
		} else if (model.style() == Style.NOKIA) {
			page = Page.NOKIA;
		} else {
			page = PhoneData.setupDone ? Page.LOCK : Page.WELCOME;
		}
	}

	private Model model() {
		return model;
	}

	/** Sunucudan: "ac|model|kirik|katli|kilif", value = telefonun seri numarasi. */
	public static void action(String action, int serial) {
		String[] parts = action.split("\\|");
		if (parts.length < 5) {
			return;
		}
		PhoneData.select(serial);
		PhoneData.kase = parts[4];
		lastFolded = parts[3].equals("1");
		Minecraft.getInstance().gui.setScreen(
				new PhoneScreen(PhoneModels.variant(parts[1]), parts[2].equals("1"), lastFolded, null));
	}

	private boolean wide() {
		return model.style() == Style.FOLD && !folded;
	}

	private boolean cover() {
		return model.style() == Style.FLIP && folded && !broken;
	}

	/** Kamera: telefon kapandiktan birkac tick sonra ekran goruntusu alir. */
	public static void cameraTick(Minecraft mc) {
		if (cameraDelay <= 0 || --cameraDelay > 0) {
			return;
		}
		try {
			Path dir = photoDir();
			Files.createDirectories(dir);
			Path out = dir.resolve("foto_" + System.currentTimeMillis() + ".png");
			Screenshot.takeScreenshot(mc.gameRenderer.mainRenderTarget(), image -> {
				try {
					image.writeToFile(out);
				} catch (Exception e) {
					// fotograf kaydedilemedi
				} finally {
					image.close();
				}
			});
		} catch (Exception e) {
			// klasor olusturulamadi
		}
		mc.gui.setScreen(new PhoneScreen(lastModel, false, lastFolded, Page.GALLERY));
	}

	private static Path photoDir() {
		return FabricLoader.getInstance().getConfigDir().resolve("deprem-foto").resolve(Integer.toString(PhoneData.serial()));
	}

	// ------------------------------------------------------------ cizim

	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
		super.extractRenderState(g, mouseX, mouseY, delta);
		hits.clear();

		int total = wide() ? 240 : W;
		scale = Math.min(2.0f, Math.min((this.height - 8) / (float) H, (this.width - 8) / (float) total));
		// Acik Fold daha genis: icerik ortada durur
		ox = (this.width - total * scale) / 2f + (wide() ? 50 * scale : 0);
		oy = (this.height - H * scale) / 2f;

		g.pose().pushMatrix();
		g.pose().translate(ox, oy);
		g.pose().scale(scale, scale);
		finishInstalls();
		// Telefonu cevirip arkasina bak
		button(g, wide() ? W + 55 : W + 5, 20, 34, 16, page == Page.BACK ? "Ön" : "Arka", 0xC0203050, () -> {
			if (page == Page.BACK) {
				page = beforeBack;
			} else {
				beforeBack = page;
				page = Page.BACK;
			}
		});
		if (cover() && page != Page.BACK) {
			drawCover(g);
		} else if (page == Page.BACK) {
			drawBack(g, model());
		} else if (model().style() == Style.NOKIA && page != Page.PAINT
				&& page != Page.PREVIEW) {
			drawNokia(g);
		} else {
			drawPhone(g);
		}
		g.pose().popMatrix();
	}

	private void drawPhone(GuiGraphicsExtractor g) {
		Model m = model();
		if (wide()) {
			drawWide(g);
		} else {
			shell(g, m);
		}
		boolean homeButton = m.style() == Style.HOME || m.style() == Style.KEYS;
		int top = homeButton ? 22 : 6;
		int bottom = homeButton ? H - 24 : H - 6;
		g.fill(wide() ? -44 : 6, top, wide() ? W + 44 : W - 6, bottom, 0xFF0B1424);
		if (wide() && !broken) {
			drawWidgets(g);
		}

		if (broken) {
			drawCracks(g, top, bottom);
		} else {
			g.text(this.font, time(), 10, top + 4, 0xFFFFFFFF, false);
			statusIcons(g, top + 4);
			drawPage(g, top + 16);
			// Alt cubuk: ana ekrana don
			if (page != Page.LOCK && page != Page.PIN && page != Page.WELCOME) {
				g.fill(W / 2 - 22, bottom - 8, W / 2 + 22, bottom - 5, 0xFFCCCCCC);
				hit(W / 2 - 30, bottom - 12, 60, 12, () -> go(Page.HOME));
			}
		}
		// Ust kisim: model tipine gore
		switch (m.style()) {
			case NOTCH -> {
				rounded(g, W / 2 - 24, top - 4, 48, 13, 4, 0xFF000000);
				g.fill(W / 2 - 10, top + 2, W / 2 + 4, top + 4, 0xFF202228);
				circle(g, W / 2 + 13, top + 3, 2, 0xFF1C2A4A);
			}
			case ISLAND -> {
				rounded(g, W / 2 - 19, top + 3, 38, 10, 5, 0xFF000000);
				circle(g, W / 2 + 12, top + 8, 2, 0xFF1C2A4A);
			}
			case PUNCH -> {
				circle(g, W / 2, top + 7, 4, 0xFF000000);
				circle(g, W / 2, top + 7, 2, 0xFF1C2A4A);
			}
			case HOME -> {
				rounded(g, W / 2 - 14, 12, 28, 4, 2, 0xFF303238);
				circle(g, W / 2 - 22, 14, 2, 0xFF1C2A4A);
				circle(g, W / 2, H - 14, 9, 0xFFB8BCC4);
				circle(g, W / 2, H - 14, 7, 0xFF101114);
				hit(W / 2 - 10, H - 21, 20, 18, () -> go(Page.HOME));
			}
			case DROP -> {
				rounded(g, W / 2 - 8, top - 2, 16, 12, 6, 0xFF000000);
				circle(g, W / 2, top + 4, 2, 0xFF1C2A4A);
			}
			case KEYS -> {
				rounded(g, W / 2 - 14, 12, 28, 4, 2, 0xFF303238);
				circle(g, W / 2 - 22, 14, 2, 0xFF1C2A4A);
				for (int i = -1; i <= 1; i++) {
					circle(g, W / 2 + i * 34, H - 14, 2, 0xFF9A9CA4);
				}
				hit(W / 2 - 10, H - 21, 20, 18, () -> go(Page.HOME));
			}
			case FLIP -> g.fill(6, H / 2, W - 6, H / 2 + 1, 0x40FFFFFF);
			case FOLD -> g.fill(W / 2, top, W / 2 + 1, bottom, 0x30FFFFFF);
			default -> { }
		}
	}

	private static void circle(GuiGraphicsExtractor g, int cx, int cy, int r, int argb) {
		for (int dy = -r; dy <= r; dy++) {
			int dx = (int) Math.round(Math.sqrt(r * r - dy * dy));
			g.fill(cx - dx, cy + dy, cx + dx, cy + dy + 1, argb);
		}
	}

	private static void rounded(GuiGraphicsExtractor g, int x, int y, int w, int h, int r, int argb) {
		for (int i = 0; i < r; i++) {
			int inset = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
			g.fill(x + inset, y + i, x + w - inset, y + i + 1, argb);
			g.fill(x + inset, y + h - i - 1, x + w - inset, y + h - i, argb);
		}
		g.fill(x, y + r, x + w, y + h - r, argb);
	}

	private static int shade(int argb, float f) {
		int r = Math.min(255, (int) ((argb >> 16 & 255) * f));
		int gr = Math.min(255, (int) ((argb >> 8 & 255) * f));
		int b = Math.min(255, (int) ((argb & 255) * f));
		return 0xFF000000 | r << 16 | gr << 8 | b;
	}

	/** Govde: yan tuslar, metal cerceve ve arka yuz / kilif. */
	private void shell(GuiGraphicsExtractor g, Model m) {
		int body = rgb;
		g.fill(-2, 46, 1, 62, shade(body, 0.7f));
		g.fill(-2, 68, 1, 92, shade(body, 0.7f));
		g.fill(-2, 96, 1, 120, shade(body, 0.7f));
		g.fill(W - 1, 74, W + 2, 108, shade(body, 0.7f));
		rounded(g, 0, 0, W, H, 14, shade(body, 0.55f));
		rounded(g, 1, 1, W - 2, H - 2, 13, shade(body, 1.3f));
		rounded(g, 2, 2, W - 4, H - 4, 12, body);
		if (PhoneData.kase.equals("yok")) {
			rounded(g, 4, 4, W - 8, H - 8, 9, page == Page.BACK ? body : 0xFF050506);
		} else {
			drawCase(g, PhoneData.kase, 4, 4, W - 8, H - 8, body);
		}
		// Alt: sarj girisi
		g.fill(W / 2 - 9, H - 3, W / 2 + 9, H - 1, 0xFF15171C);
	}

	private void statusIcons(GuiGraphicsExtractor g, int y) {
		for (int i = 0; i < 4; i++) {
			g.fill(W - 46 + i * 3, y + 6 - i * 2, W - 44 + i * 3, y + 7, 0xFFFFFFFF);
		}
		g.fill(W - 30, y, W - 14, y + 7, 0xFFFFFFFF);
		g.fill(W - 29, y + 1, W - 15, y + 6, 0xFF0B1424);
		g.fill(W - 28, y + 2, W - 19, y + 5, 0xFF55DD55);
		g.fill(W - 14, y + 2, W - 12, y + 5, 0xFFFFFFFF);
	}

	private void lens(GuiGraphicsExtractor g, int x, int y, int size) {
		int r = size / 2;
		int cx = x + r;
		int cy = y + r;
		circle(g, cx, cy, r, 0xFFC4C7CE);
		circle(g, cx, cy, r - 2, 0xFF2A2C32);
		circle(g, cx, cy, r - 4, 0xFF05070C);
		circle(g, cx, cy, Math.max(2, r - 7), 0xFF142650);
		circle(g, cx - r / 4, cy - r / 4, Math.max(1, r / 6), 0xFFBFD4FF);
	}

	/** Telefonun arkasi: kilif + modele gore kamera duzeni. */
	private void drawBack(GuiGraphicsExtractor g, Model m) {
		shell(g, m);
		// Camdaki parlama
		for (int i = 0; i < 5; i++) {
			g.fill(16 + i * 7, 6, 22 + i * 7, H - 6, (0x20 - i * 5) << 24 | 0xFFFFFF);
		}
		int dark = 0xE0202228;
		switch (PhoneModels.camera(m)) {
			case 0 -> {
				lens(g, 14, 12, 20);
				g.fill(40, 19, 46, 25, 0xFFFFF0B0);
			}
			case 1 -> {
				rounded(g, 10, 10, 26, 52, 12, dark);
				lens(g, 13, 13, 20);
				lens(g, 13, 39, 20);
				g.fill(42, 32, 48, 38, 0xFFFFF0B0);
			}
			case 2 -> {
				rounded(g, 8, 8, 64, 64, 14, dark);
				lens(g, 12, 12, 26);
				lens(g, 12, 42, 26);
				lens(g, 42, 27, 26);
				g.fill(52, 14, 58, 20, 0xFFFFF0B0);
			}
			case 3 -> {
				rounded(g, 6, 8, W - 12, 52, 14, dark);
				lens(g, 14, 20, 26);
				lens(g, 44, 14, 20);
				lens(g, 44, 36, 20);
				circle(g, W - 20, 34, 4, 0xFFFFF0B0);
			}
			case 10 -> {
				rounded(g, 8, 8, 62, 62, 14, dark);
				lens(g, 13, 13, 24);
				lens(g, 41, 13, 24);
				lens(g, 13, 41, 24);
				lens(g, 41, 41, 24);
				circle(g, 80, 18, 4, 0xFFFFF0B0);
			}
			case 9 -> {
				rounded(g, 8, 10, W - 16, 36, 16, dark);
				lens(g, 14, 14, 28);
				circle(g, W - 24, 28, 4, 0xFFFFF0B0);
			}
			case 4 -> {
				lens(g, 14, 12, 22);
				lens(g, 14, 38, 22);
				lens(g, 14, 64, 22);
				g.fill(44, 20, 50, 26, 0xFFFFF0B0);
			}
			case 5 -> {
				g.fill(12, H / 2 - 74, W - 12, H / 2 - 6, 0xFF000000);
				center(g, time(), W / 2, H / 2 - 46, 0xFFFFFFFF);
				g.fill(6, H / 2, W - 6, H / 2 + 3, 0x80FFFFFF);
				lens(g, 14, H / 2 - 30, 20);
				lens(g, 38, H / 2 - 30, 20);
			}
			case 6 -> {
				circle(g, 71, 38, 29, dark);
				lens(g, 52, 20, 18);
				lens(g, 72, 20, 18);
				lens(g, 62, 40, 18);
			}
			case 7 -> {
				g.fill(24, 30, W - 24, 34, 0xFF9AA0B4);
				g.fill(22, 60, W - 22, H - 20, 0x30FFFFFF);
			}
			default -> {
				lens(g, W / 2 - 13, 18, 26);
				g.fill(W / 2 + 20, 28, W / 2 + 26, 34, 0xFFFFF0B0);
			}
		}
		g.fill(14, H - 34, W - 14, H - 20, 0xA0000000);
		center(g, m.name().replace("Galaxy ", ""), W / 2, H - 31, 0xFFFFFFFF);
	}

	/** Acik Fold: genis govde. */
	private void drawWide(GuiGraphicsExtractor g) {
		rounded(g, -50, 0, W + 100, H, 14, shade(rgb, 0.55f));
		rounded(g, -49, 1, W + 98, H - 2, 13, shade(rgb, 1.3f));
		rounded(g, -48, 2, W + 96, H - 4, 12, PhoneData.kase.equals("yok") ? 0xFF050506 : rgb);
		if (!PhoneData.kase.equals("yok")) {
			drawCase(g, PhoneData.kase, -46, 4, W + 92, H - 8, rgb);
		}
	}

	private void drawWidgets(GuiGraphicsExtractor g) {
		rounded(g, -40, 30, 36, 40, 6, 0xFF1A2744);
		center(g, time(), -22, 46, 0xFFFFFFFF);
		rounded(g, W + 4, 30, 36, 40, 6, 0xFF1A2744);
		center(g, Integer.toString(LocalDate.now().getDayOfMonth()), W + 22, 46, 0xFFFF5555);
		g.fill(W / 2, 8, W / 2 + 1, H - 8, 0x20FFFFFF);
	}

	/** Katli Flip: kucuk kapak ekrani. */
	private void drawCover(GuiGraphicsExtractor g) {
		int y = 60;
		rounded(g, 0, y, W, 136, 16, shade(rgb, 0.55f));
		rounded(g, 2, y + 2, W - 4, 132, 14, rgb);
		if (!PhoneData.kase.equals("yok")) {
			drawCase(g, PhoneData.kase, 5, y + 5, W - 10, 126, rgb);
		}
		rounded(g, 12, y + 10, W - 24, 92, 12, 0xFF05070C);
		center(g, time(), W / 2, y + 20, 0xFFFFFFFF);
		center(g, LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), W / 2, y + 32, 0xFF9FB3D1);
		List<QuakeHistory.Entry> all = QuakeHistory.all();
		if (!all.isEmpty() && System.currentTimeMillis() - all.get(0).timeMillis() < 300_000L) {
			QuakeHistory.Entry e = all.get(0);
			center(g, e.seconds() < 0 ? "Sallantı var!" : "Şiddet " + EarthquakeManager.f1(e.data().magnitude()),
					W / 2, y + 52, 0xFFFF6060);
		}
		center(g, "Açmak için:", W / 2, y + 72, 0xFF9FB3D1);
		center(g, "Shift+sağ tık", W / 2, y + 84, 0xFF9FB3D1);
		lens(g, 24, y + 106, 22);
		lens(g, 52, y + 106, 22);
	}

	private void drawCracks(GuiGraphicsExtractor g, int top, int bottom) {
		Random r = new Random(7);
		for (int i = 0; i < 14; i++) {
			float x = 60 + r.nextInt(20);
			float y = 90 + r.nextInt(20);
			double a = r.nextDouble() * Math.PI * 2;
			for (int s = 0; s < 120; s++) {
				a += (r.nextDouble() - 0.5) * 0.35;
				x += (float) Math.cos(a);
				y += (float) Math.sin(a);
				if (x < 7 || x > W - 8 || y < top + 1 || y > bottom - 2) {
					break;
				}
				g.fill((int) x, (int) y, (int) x + 1, (int) y + 1, 0xFFDDE8FF);
			}
		}
		center(g, "Ekran kırık!", W / 2, bottom - 46, 0xFFFF5555);
		center(g, "/deprem telefon", W / 2, bottom - 32, 0xFFFFFFFF);
		center(g, "tamir", W / 2, bottom - 22, 0xFFFFFFFF);
	}

	private void drawPage(GuiGraphicsExtractor g, int y) {
		long left = splashUntil - System.currentTimeMillis();
		if (left > 0) {
			// Yukleme ekrani
			AppIcons.draw(g, splashApp, W / 2 - 22, y + 40, 44);
			center(g, splashApp, W / 2, y + 92, 0xFFFFFFFF);
			center(g, "Yükleniyor...", W / 2, y + 108, 0xFF9FB3D1);
			g.fill(30, y + 124, W - 30, y + 128, 0xFF2B3A55);
			g.fill(30, y + 124, 30 + (int) ((W - 60) * (1 - left / 700.0)), y + 128, 0xFF55DD55);
			return;
		}
		switch (page) {
			case WELCOME -> pageWelcome(g, y);
			case LOCK -> pageLock(g, y);
			case PIN, SETPIN -> pagePin(g, y);
			case HOME -> pageHome(g, y);
			case QUAKE -> pageQuake(g, y);
			case SETTINGS -> pageSettings(g, y);
			case CAMERA -> pageCamera(g, y);
			case GALLERY -> pageGallery(g, y);
			case STORE -> pageStore(g, y);
			case MINI -> {
				if (Arcade.has(miniApp)) {
					arcade.draw(miniApp, g, y);
				} else {
					mini.draw(miniApp, g, y);
				}
			}
			case PAINT -> pagePaint(g, y);
			case PREVIEW -> pagePreview(g, y);
			case SNAKE -> pageSnake(g, y);
			case CALC -> pageCalc(g, y);
			case CLOCK -> pageClock(g, y);
			case COMPASS -> pageCompass(g, y);
			case NOTES -> pageNotes(g, y);
			case XOX -> pageXox(g, y);
			case WEATHER -> pageWeather(g, y);
			default -> pageHome(g, y);
		}
	}

	private void pageWelcome(GuiGraphicsExtractor g, int y) {
		center(g, "Merhaba!", W / 2, y + 30, 0xFFFFFFFF);
		center(g, model().name(), W / 2, y + 48, 0xFF9FB3D1);
		button(g, 30, y + 90, 80, 18, "Başla", 0xFF2070E0, () -> {
			PhoneData.setupDone = true;
			PhoneData.save();
			go(Page.HOME);
		});
		button(g, 30, y + 114, 80, 18, "Şifre koy", 0xFF2B3A55, () -> {
			PhoneData.setupDone = true;
			go(Page.SETPIN);
		});
	}

	private void pageLock(GuiGraphicsExtractor g, int y) {
		center(g, time(), W / 2, y + 20, 0xFFFFFFFF);
		center(g, LocalDate.now().format(DateTimeFormatter.ofPattern("dd.MM.yyyy")), W / 2, y + 34, 0xFF9FB3D1);
		List<QuakeHistory.Entry> all = QuakeHistory.all();
		if (PhoneData.installed.contains("Deprem") && !all.isEmpty() && System.currentTimeMillis() - all.get(0).timeMillis() < 300_000L) {
			QuakeHistory.Entry e = all.get(0);
			g.fill(12, y + 56, W - 12, y + 92, 0xFFB02828);
			center(g, "Deprem bildirimi", W / 2, y + 62, 0xFFFFFFFF);
			center(g, e.seconds() < 0 ? "Sallantı var!" : "Şiddet " + EarthquakeManager.f1(e.data().magnitude()),
					W / 2, y + 76, 0xFFFFFFFF);
			hit(12, y + 56, W - 24, 36, () -> unlock(Page.QUAKE));
		}
		button(g, 30, y + 150, 80, 18, "Kilidi aç", 0xFF2B3A55, () -> unlock(Page.HOME));
	}

	private void unlock(Page next) {
		if (PhoneData.pin.isEmpty()) {
			go(next);
		} else {
			go(Page.PIN);
		}
	}

	private void pagePin(GuiGraphicsExtractor g, int y) {
		center(g, page == Page.PIN ? "Şifreyi gir" : "Yeni şifre (4 sayı)", W / 2, y + 6, 0xFFFFFFFF);
		center(g, "●".repeat(entry.length()) + "○".repeat(4 - entry.length()), W / 2, y + 20, 0xFFFFFFFF);
		center(g, message, W / 2, y + 32, 0xFFFF7777);
		String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "Sil", "0", "Geri"};
		for (int i = 0; i < keys.length; i++) {
			String k = keys[i];
			button(g, 18 + (i % 3) * 36, y + 46 + (i / 3) * 28, 32, 24, k, 0xFF2B3A55, () -> pinKey(k));
		}
	}

	private void pinKey(String k) {
		message = "";
		if (k.equals("Geri")) {
			go(page == Page.PIN ? Page.LOCK : Page.SETTINGS);
		} else if (k.equals("Sil")) {
			if (!entry.isEmpty()) {
				entry = entry.substring(0, entry.length() - 1);
			}
		} else if (entry.length() < 4) {
			entry += k;
			if (entry.length() == 4) {
				if (page == Page.SETPIN) {
					PhoneData.pin = entry;
					PhoneData.save();
					go(Page.HOME);
				} else if (entry.equals(PhoneData.pin)) {
					go(Page.HOME);
				} else {
					entry = "";
					message = "Yanlış şifre";
				}
			}
		}
	}

	private String storeName() {
		return model().brand().equals("iPhone") ? "App Store" : "Play Store";
	}

	private void pageHome(GuiGraphicsExtractor g, int y) {
		// Duvar kagidi: fotograf ya da modele gore renk gecisi
		if (PhoneData.wall.equals("foto")) {
			PhoneData.photo.draw(g, 6, y - 2, W - 12, 176);
		} else if (PhoneData.wall.equals("paint")) {
			PhoneData.paint.draw(g, 6, y - 2, W - 12, 176);
		} else {
			int seed = model().name().hashCode();
			for (int i = 0; i < 11; i++) {
				int r = 20 + Math.floorMod(seed, 90) + i * 6;
				int b = 90 + Math.floorMod(seed >> 8, 90) - i * 4;
				g.fill(6, y - 2 + i * 16, W - 6, y + 14 + i * 16, 0xFF000000 | r << 16 | 40 << 8 | b);
			}
		}
		// Yeni telefonda sadece magaza ve ayarlar var
		List<String> apps = new ArrayList<>(Arrays.asList("Mağaza", "Ayarlar"));
		for (String installed : PhoneData.installed) {
			if (AppIcons.ALL.containsKey(installed)) {
				apps.add(installed);
			}
		}
		int pages = (apps.size() + 11) / 12;
		int p = Math.floorMod(homePage, pages);
		for (int i = 0; i < 12 && p * 12 + i < apps.size(); i++) {
			String app = apps.get(p * 12 + i);
			int x = 11 + (i % 3) * 42;
			int iy = y + 3 + (i / 3) * 38;
			AppIcons.draw(g, app, x + 6, iy, 24);
			center(g, app.equals("Mağaza") ? storeName().replace(" Store", "") : app, x + 18, iy + 27, 0xFFFFFFFF);
			hit(x, iy - 1, 38, 37, () -> openApp(app));
		}
		if (pages > 1) {
			button(g, 14, y + 157, 22, 13, "<", 0x80000000, () -> homePage--);
			center(g, (p + 1) + " / " + pages, W / 2, y + 160, 0xFFFFFFFF);
			button(g, W - 36, y + 157, 22, 13, ">", 0x80000000, () -> homePage++);
		}
	}

	private void openApp(String app) {
		splashApp = app;
		splashUntil = System.currentTimeMillis() + 700L;
		switch (app) {
			case "Deprem" -> go(Page.QUAKE);
			case "Kamera" -> go(Page.CAMERA);
			case "Galeri" -> go(Page.GALLERY);
			case "Ayarlar" -> go(Page.SETTINGS);
			case "Mağaza" -> {
				storeDetail = null;
				query = "";
				go(Page.STORE);
			}
			case "Yılan" -> {
				snake = new SnakeGame(18, 20);
				go(Page.SNAKE);
			}
			case "Paint" -> go(Page.PAINT);
			case "XOX" -> {
				Arrays.fill(xox, 0);
				xoxResult = "";
				go(Page.XOX);
			}
			case "Hesap" -> go(Page.CALC);
			case "Saat" -> go(Page.CLOCK);
			case "Pusula" -> go(Page.COMPASS);
			case "Notlar" -> go(Page.NOTES);
			case "Hava" -> go(Page.WEATHER);
			default -> {
				miniApp = app;
				if (Arcade.has(app)) {
					arcade.reset(app);
				} else {
					mini.reset(app);
				}
				go(Page.MINI);
			}
		}
	}

	private void go(Page next) {
		page = next;
		entry = "";
		message = "";
		listPage = 0;
		shownPath = null;
		shown = null;
	}

	private void pageQuake(GuiGraphicsExtractor g, int y) {
		center(g, "DEPREM TAKİP", W / 2, y, 0xFFFFFFFF);
		List<QuakeHistory.Entry> all = QuakeHistory.all();
		if (all.isEmpty()) {
			center(g, "Kayıt yok.", W / 2, y + 30, 0xFF7FD18B);
			return;
		}
		QuakeHistory.Entry last = all.get(0);
		DepremStartPayload d = last.data();
		if (last.seconds() < 0) {
			center(g, "Ölçülüyor...", W / 2, y + 30, 0xFFFFFF55);
			return;
		}
		String[] lines = {
				"Şiddet: " + EarthquakeManager.f1(d.magnitude()),
				"Derinlik: " + EarthquakeManager.f1(d.depthKm()) + " km",
				"Uzaklık: " + EarthquakeManager.f1(d.distanceKm()) + " km",
				"Yön: " + d.direction(),
				"Süre: " + last.seconds() + " sn",
				QuakeMath.feltLabel(d.felt())};
		for (int i = 0; i < lines.length; i++) {
			g.text(this.font, lines[i], 12, y + 18 + i * 12, 0xFFFFFFFF, false);
		}
		for (int i = 1; i < all.size() && i < 6; i++) {
			QuakeHistory.Entry e = all.get(i);
			g.text(this.font, EarthquakeManager.f1(e.data().magnitude()) + " | "
					+ EarthquakeManager.f1(e.data().distanceKm()) + " km", 12, y + 90 + i * 11, 0xFF9FB3D1, false);
		}
	}

	private static void command(String cmd) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.connection.sendCommand(cmd);
		}
	}

	private void stepper(GuiGraphicsExtractor g, int y, String label, Runnable minus, Runnable plus) {
		g.text(this.font, label, 12, y + 3, 0xFFFFFFFF, false);
		button(g, W - 46, y, 16, 14, "-", 0xFF2B3A55, minus);
		button(g, W - 26, y, 16, 14, "+", 0xFF2B3A55, plus);
	}

	private void pageSettings(GuiGraphicsExtractor g, int y) {
		center(g, "AYARLAR", W / 2, y, 0xFFFFFFFF);
		center(g, model().name(), W / 2, y + 15, 0xFF9FB3D1);
		button(g, 12, y + 29, W - 24, 14, PhoneData.pin.isEmpty() ? "Şifre ekle" : "Şifre değiştir",
				0xFF2B3A55, () -> go(Page.SETPIN));
		if (!PhoneData.pin.isEmpty()) {
			button(g, 12, y + 46, W - 24, 14, "Şifreyi kaldır", 0xFF602030, () -> {
				PhoneData.pin = "";
				PhoneData.save();
			});
		}
		stepper(g, y + 66, "Ses %" + DepremConfig.telSes,
				() -> command("deprem telefon ses " + Math.max(0, DepremConfig.telSes - 10)),
				() -> command("deprem telefon ses " + Math.min(100, DepremConfig.telSes + 10)));
		stepper(g, y + 84, "Hız " + DepremConfig.telHiz + "x",
				() -> command("deprem telefon ses hiz " + Math.max(1, DepremConfig.telHiz - 1) + "x"),
				() -> command("deprem telefon ses hiz " + Math.min(10, DepremConfig.telHiz + 1) + "x"));
		stepper(g, y + 102, "Tekrar " + DepremConfig.telTekrar,
				() -> command("deprem telefon tekrar " + Math.max(1, DepremConfig.telTekrar - 1)),
				() -> command("deprem telefon tekrar " + Math.min(10, DepremConfig.telTekrar + 1)));
		String type = DepremConfig.telUyari;
		String next = type.equals("sesli") ? "bildirim" : type.equals("bildirim") ? "ikisi" : "sesli";
		button(g, 12, y + 122, W - 24, 14, "Uyarı: " + type, 0xFF2B3A55, () -> command("deprem telefon uyari " + next));
		button(g, 12, y + 139, W - 24, 14, "Uyarıyı dene", 0xFF209050, () -> command("deprem telefon deneme"));
	}

	private void pageCamera(GuiGraphicsExtractor g, int y) {
		center(g, "KAMERA", W / 2, y, 0xFFFFFFFF);
		center(g, "Neyi çekeceksen", W / 2, y + 40, 0xFF9FB3D1);
		center(g, "ona bak ve bas.", W / 2, y + 52, 0xFF9FB3D1);
		g.fill(W / 2 - 18, y + 90, W / 2 + 18, y + 126, 0xFFFFFFFF);
		g.fill(W / 2 - 13, y + 95, W / 2 + 13, y + 121, 0xFFD03030);
		hit(W / 2 - 18, y + 90, 36, 36, () -> {
			cameraDelay = 4;
			Minecraft.getInstance().gui.setScreen(null);
		});
	}

	private List<Path> photos() {
		List<Path> list = new ArrayList<>();
		File[] files = photoDir().toFile().listFiles();
		if (files != null) {
			Arrays.sort(files, (a, b) -> b.getName().compareTo(a.getName()));
			for (File f : files) {
				list.add(f.toPath());
			}
		}
		return list;
	}

	private void pageGallery(GuiGraphicsExtractor g, int y) {
		center(g, "GALERİ", W / 2, y, 0xFFFFFFFF);
		List<Path> list = photos();
		if (list.isEmpty()) {
			center(g, "Fotoğraf yok.", W / 2, y + 40, 0xFF9FB3D1);
			return;
		}
		int i = Math.floorMod(photoIndex, list.size());
		Path path = list.get(i);
		if (!path.equals(shownPath)) {
			shown = Pic.load(path, 64, 36);
			// Dosya henuz yaziliyorsa sonraki karede tekrar dene
			shownPath = shown == null ? null : path;
		}
		if (shown != null) {
			shown.draw(g, 9, y + 18, 122, 69);
		}
		center(g, (i + 1) + " / " + list.size(), W / 2, y + 94, 0xFF9FB3D1);
		button(g, 16, y + 108, 30, 16, "<", 0xFF2B3A55, () -> photoIndex--);
		button(g, W - 46, y + 108, 30, 16, ">", 0xFF2B3A55, () -> photoIndex++);
		button(g, 20, y + 132, 100, 16, "Duvar kağıdı", 0xFF2070E0, () -> {
			Pic p = Pic.load(path, PhoneData.photo.w, PhoneData.photo.h);
			if (p != null) {
				dropped = p;
				go(Page.PREVIEW);
			}
		});
		button(g, 20, y + 152, 100, 16, "Sil", 0xFF602030, () -> {
			path.toFile().delete();
			shownPath = null;
			shown = null;
		});
	}

	// ------------------------------------------------------------ App Store / Play Store

	private static void finishInstalls() {
		Iterator<Map.Entry<String, Long>> it = INSTALLING.entrySet().iterator();
		while (it.hasNext()) {
			Map.Entry<String, Long> e = it.next();
			String[] key = e.getKey().split(":", 2);
			// Indirme yalnizca baslatildigi telefona iner
			if (Integer.parseInt(key[0]) == PhoneData.serial() && System.currentTimeMillis() - e.getValue() >= 2500L) {
				PhoneData.installed.add(key[1]);
				PhoneData.save();
				it.remove();
			}
		}
	}

	private void storeButton(GuiGraphicsExtractor g, String app, int x, int y, int w) {
		boolean apple = model().brand().equals("iPhone");
		String key = PhoneData.serial() + ":" + app;
		Long start = INSTALLING.get(key);
		if (start != null) {
			int percent = (int) Math.min(99, (System.currentTimeMillis() - start) / 25);
			g.fill(x, y, x + w, y + 13, 0xFFD8DCE4);
			g.fill(x, y, x + w * percent / 100, y + 13, apple ? 0xFF2070E0 : 0xFF01875F);
			center(g, "%" + percent, x + w / 2, y + 3, 0xFF000000);
			return;
		}
		boolean has = PhoneData.installed.contains(app);
		String label = has ? "Aç" : apple ? "AL" : "Yükle";
		if (apple) {
			g.fill(x, y, x + w, y + 13, 0xFFE9EAF0);
			center(g, label, x + w / 2, y + 3, 0xFF007AFF);
		} else {
			g.fill(x, y, x + w, y + 13, 0xFF01875F);
			center(g, label, x + w / 2, y + 3, 0xFFFFFFFF);
		}
		hit(x, y, w, 13, () -> {
			if (PhoneData.installed.contains(app)) {
				openApp(app);
			} else {
				INSTALLING.put(key, System.currentTimeMillis());
			}
		});
	}

	private void dark(GuiGraphicsExtractor g, String text, int x, int y, int argb) {
		g.text(this.font, text, x, y, argb, false);
	}

	private void pageStore(GuiGraphicsExtractor g, int y) {
		boolean apple = model().brand().equals("iPhone");
		g.fill(6, y - 2, W - 6, y + 172, 0xFFFFFFFF);
		if (storeDetail != null) {
			storeDetail(g, y);
			return;
		}
		if (apple) {
			dark(g, "App Store", 11, y + 2, 0xFF000000);
			g.fill(10, y + 13, W - 10, y + 25, 0xFFE9EAF0);
		} else {
			g.fill(10, y + 1, W - 10, y + 25, 0xFFEEF1F6);
			dark(g, "Play Store", 14, y + 3, 0xFF01875F);
		}
		dark(g, query.isEmpty() ? "Ara (yaz)" : query + "_", 14, y + 15, 0xFF70747C);
		String[] tabs = {"Oyunlar", "Uygulamalar"};
		for (int i = 0; i < 2; i++) {
			int idx = i;
			int x = i == 0 ? 12 : 66;
			int width = this.font.width(tabs[i]);
			dark(g, tabs[i], x, y + 30, i == storeTab ? (apple ? 0xFF007AFF : 0xFF01875F) : 0xFF70747C);
			if (i == storeTab) {
				g.fill(x, y + 40, x + width, y + 42, apple ? 0xFF007AFF : 0xFF01875F);
			}
			hit(x, y + 28, width, 14, () -> {
				storeTab = idx;
				listPage = 0;
			});
		}
		List<String> list = new ArrayList<>();
		for (Map.Entry<String, AppIcons.App> e : AppIcons.ALL.entrySet()) {
			String kind = e.getValue().kind();
			if (kind.isEmpty()) continue;
			boolean match = query.isEmpty() ? kind.equals(storeTab == 0 ? "Oyun" : "Araç")
					: e.getKey().toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
			if (match) list.add(e.getKey());
		}
		int per = 4;
		int pages = Math.max(1, (list.size() + per - 1) / per);
		int p = Math.floorMod(listPage, pages);
		for (int i = 0; i < per && p * per + i < list.size(); i++) {
			String app = list.get(p * per + i);
			int iy = y + 46 + i * 27;
			AppIcons.draw(g, app, 10, iy, 22);
			dark(g, app, 36, iy + 2, 0xFF000000);
			dark(g, apple ? AppIcons.ALL.get(app).kind() : "4." + (app.length() % 5 + 4) + " ★",
					36, iy + 13, 0xFF70747C);
			hit(10, iy, 84, 24, () -> storeDetail = app);
			storeButton(g, app, W - 44, iy + 5, 34);
		}
		if (pages > 1) {
			button(g, 14, y + 156, 22, 13, "<", 0xFF9AA0AA, () -> listPage--);
			center(g, (p + 1) + " / " + pages, W / 2, y + 159, 0xFF000000);
			button(g, W - 36, y + 156, 22, 13, ">", 0xFF9AA0AA, () -> listPage++);
		}
	}

	private void storeDetail(GuiGraphicsExtractor g, int y) {
		String app = storeDetail;
		AppIcons.App info = AppIcons.ALL.get(app);
		dark(g, "< Geri", 11, y + 2, 0xFF007AFF);
		hit(8, y, 44, 13, () -> storeDetail = null);
		AppIcons.draw(g, app, 11, y + 16, 34);
		dark(g, app, 50, y + 19, 0xFF000000);
		dark(g, "Deprem Stüdyo", 50, y + 30, 0xFF70747C);
		storeButton(g, app, 50, y + 42, 50);
		dark(g, info.kind() + " • 4." + (app.length() % 5 + 4) + " ★ • " + (app.length() * 3) + " MB",
				11, y + 62, 0xFF70747C);
		dark(g, info.about(), 11, y + 76, 0xFF000000);
		// Onizleme resimleri
		g.fill(11, y + 92, 67, y + 150, info.back());
		AppIcons.draw(g, app, 19, y + 100, 40);
		g.fill(73, y + 92, 129, y + 150, 0xFF0B1424);
		AppIcons.draw(g, app, 90, y + 98, 22);
		center(g, app, 101, y + 126, 0xFFFFFFFF);
		if (PhoneData.installed.contains(app)) {
			button(g, 40, y + 154, 60, 14, "Kaldır", 0xFFB02838, () -> {
				PhoneData.installed.remove(app);
				PhoneData.save();
			});
		}
	}

	private void pagePaint(GuiGraphicsExtractor g, int y) {
		Pic p = PhoneData.paint;
		p.draw(g, 10, y, p.w * 3, p.h * 3);
		for (int i = 0; i < PALETTE.length; i++) {
			int idx = i;
			int x = 110 + (i % 2) * 12;
			int iy = y + (i / 2) * 13;
			if (i == color) {
				g.fill(x - 1, iy - 1, x + 11, iy + 12, 0xFFFFFF55);
			}
			g.fill(x, iy, x + 10, iy + 11, PALETTE[i]);
			hit(x, iy, 10, 11, () -> color = idx);
		}
		button(g, 109, y + 84, 24, 13, "Silgi", 0xFF2B3A55, () -> color = 1);
		button(g, 109, y + 100, 24, 13, "Dol", 0xFF2B3A55, () -> Arrays.fill(p.px, PALETTE[color]));
		button(g, 109, y + 116, 24, 13, "Sil", 0xFF602030, () -> Arrays.fill(p.px, 0xFFFFFFFF));
		button(g, 10, y + 171, 96, 14, "Duvar kağıdı", 0xFF2070E0, () -> {
			PhoneData.wall = "paint";
			PhoneData.save();
			go(Page.HOME);
		});
	}

	private void paintAt(double lx, double ly) {
		Pic p = PhoneData.paint;
		int top = (model().style() == Style.HOME || model().style() == Style.KEYS ? 22 : 6) + 16;
		int cx = (int) Math.floor((lx - 10) / 3);
		int cy = (int) Math.floor((ly - top) / 3);
		if (cx >= 0 && cx < p.w && cy >= 0 && cy < p.h) {
			p.px[cy * p.w + cx] = PALETTE[color];
		}
	}

	private void pagePreview(GuiGraphicsExtractor g, int y) {
		center(g, "Böyle duracak:", W / 2, y, 0xFFFFFFFF);
		if (dropped == null) {
			center(g, "Resim yok.", W / 2, y + 40, 0xFF9FB3D1);
			return;
		}
		g.fill(42, y + 16, 98, y + 132, 0xFF15171C);
		dropped.draw(g, 45, y + 19, 50, 110);
		button(g, 14, y + 152, 52, 18, "Ekle", 0xFF209050, () -> {
			System.arraycopy(dropped.px, 0, PhoneData.photo.px, 0, dropped.px.length);
			PhoneData.wall = "foto";
			PhoneData.save();
			go(Page.HOME);
		});
		button(g, 74, y + 152, 52, 18, "İptal", 0xFF602030, () -> go(Page.HOME));
	}

	private void pageSnake(GuiGraphicsExtractor g, int y) {
		if (snake == null) {
			snake = new SnakeGame(18, 20);
		}
		snake.update();
		center(g, "Skor: " + snake.score(), W / 2, y - 2, 0xFFFFFFFF);
		drawSnake(g, 16, y + 9, 6, 0xFF102810, 0xFF55DD55, 0xFFFF5555);
		if (snake.dead) {
			button(g, 35, y + 60, 70, 18, "Tekrar", 0xFF2070E0, () -> snake = new SnakeGame(18, 20));
		}
		button(g, 58, y + 134, 24, 15, "▲", 0xFF2B3A55, () -> snake.turn(0, -1));
		button(g, 30, y + 151, 24, 15, "◀", 0xFF2B3A55, () -> snake.turn(-1, 0));
		button(g, 58, y + 151, 24, 15, "▼", 0xFF2B3A55, () -> snake.turn(0, 1));
		button(g, 86, y + 151, 24, 15, "▶", 0xFF2B3A55, () -> snake.turn(1, 0));
	}

	private void drawSnake(GuiGraphicsExtractor g, int x, int y, int cell, int back, int body, int food) {
		g.fill(x, y, x + snake.w * cell, y + snake.h * cell, back);
		for (int[] s : snake.body) {
			g.fill(x + s[0] * cell, y + s[1] * cell, x + (s[0] + 1) * cell - 1, y + (s[1] + 1) * cell - 1, body);
		}
		g.fill(x + snake.food[0] * cell, y + snake.food[1] * cell,
				x + (snake.food[0] + 1) * cell - 1, y + (snake.food[1] + 1) * cell - 1, food);
	}

	private void pageCalc(GuiGraphicsExtractor g, int y) {
		g.fill(12, y, W - 12, y + 24, 0xFF000000);
		g.text(this.font, calc, W - 16 - this.font.width(calc), y + 8, 0xFFFFFFFF, false);
		String[] keys = {"7", "8", "9", "/", "4", "5", "6", "x", "1", "2", "3", "-", "C", "0", "=", "+"};
		for (int i = 0; i < keys.length; i++) {
			String k = keys[i];
			button(g, 14 + (i % 4) * 29, y + 32 + (i / 4) * 28, 26, 24, k, 0xFF2B3A55, () -> calcKey(k.charAt(0)));
		}
	}

	private void calcKey(char k) {
		if (Character.isDigit(k)) {
			if (calcFresh) {
				calc = "";
			}
			calcFresh = false;
			if (calc.length() < 12) {
				calc = calc.equals("0") ? String.valueOf(k) : calc + k;
			}
			return;
		}
		if (k == 'C') {
			calc = "0";
			calcOp = 0;
			calcFresh = true;
			return;
		}
		double v;
		try {
			v = Double.parseDouble(calc);
		} catch (NumberFormatException e) {
			v = 0;
		}
		if (calcOp != 0 && !calcFresh) {
			v = switch (calcOp) {
				case '+' -> calcStored + v;
				case '-' -> calcStored - v;
				case 'x' -> calcStored * v;
				default -> v == 0 ? Double.NaN : calcStored / v;
			};
			calc = Double.isNaN(v) ? "Hata" : v == Math.rint(v) && Math.abs(v) < 1e12
					? Long.toString((long) v) : String.format("%.4f", v).replace(',', '.');
		}
		calcStored = v;
		calcOp = k == '=' ? 0 : k;
		calcFresh = true;
	}

	private void pageClock(GuiGraphicsExtractor g, int y) {
		center(g, "SAAT", W / 2, y, 0xFFFFFFFF);
		center(g, LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm:ss")), W / 2, y + 30, 0xFFFFFFFF);
		long ms = stopwatchStart == 0 ? 0
				: (stopwatchStop == 0 ? System.currentTimeMillis() : stopwatchStop) - stopwatchStart;
		center(g, "Kronometre", W / 2, y + 70, 0xFF9FB3D1);
		center(g, String.format("%02d:%02d.%d", ms / 60000, ms / 1000 % 60, ms / 100 % 10), W / 2, y + 86, 0xFFFFFF55);
		button(g, 20, y + 110, 46, 16, stopwatchStart != 0 && stopwatchStop == 0 ? "Dur" : "Başla", 0xFF209050, () -> {
			if (stopwatchStart != 0 && stopwatchStop == 0) {
				stopwatchStop = System.currentTimeMillis();
			} else {
				stopwatchStart = System.currentTimeMillis();
				stopwatchStop = 0;
			}
		});
		button(g, 74, y + 110, 46, 16, "Sıfırla", 0xFF602030, () -> {
			stopwatchStart = 0;
			stopwatchStop = 0;
		});
	}

	private void pageCompass(GuiGraphicsExtractor g, int y) {
		center(g, "PUSULA", W / 2, y, 0xFFFFFFFF);
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null) {
			return;
		}
		double yaw = Math.toRadians(mc.player.getYRot());
		center(g, QuakeMath.direction(-Math.sin(yaw) * 1000, Math.cos(yaw) * 1000), W / 2, y + 40, 0xFFFFFF55);
		center(g, "X: " + (int) Math.floor(mc.player.getX()), W / 2, y + 70, 0xFFFFFFFF);
		center(g, "Y: " + (int) Math.floor(mc.player.getY()), W / 2, y + 84, 0xFFFFFFFF);
		center(g, "Z: " + (int) Math.floor(mc.player.getZ()), W / 2, y + 98, 0xFFFFFFFF);
	}

	private void pageWeather(GuiGraphicsExtractor g, int y) {
		center(g, "HAVA DURUMU", W / 2, y, 0xFFFFFFFF);
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null) {
			String s = mc.level.isThundering() ? "Fırtınalı" : mc.level.isRaining() ? "Yağışlı" : "Açık";
			center(g, s, W / 2, y + 50, 0xFFFFFF55);
		}
	}

	private void pageNotes(GuiGraphicsExtractor g, int y) {
		center(g, "NOTLAR (yaz)", W / 2, y, 0xFFFFFFFF);
		String text = PhoneData.note + "_";
		int line = 0;
		StringBuilder row = new StringBuilder();
		for (char c : text.toCharArray()) {
			if (c == '\n' || this.font.width(row.toString() + c) > W - 28) {
				g.text(this.font, row.toString(), 12, y + 16 + line++ * 11, 0xFFFFFFFF, false);
				row.setLength(0);
			}
			if (c != '\n') {
				row.append(c);
			}
		}
		g.text(this.font, row.toString(), 12, y + 16 + line * 11, 0xFFFFFFFF, false);
	}

	private void pageXox(GuiGraphicsExtractor g, int y) {
		center(g, "XOX", W / 2, y, 0xFFFFFFFF);
		for (int i = 0; i < 9; i++) {
			int idx = i;
			button(g, 25 + (i % 3) * 31, y + 16 + (i / 3) * 31, 29, 29,
					xox[i] == 1 ? "X" : xox[i] == 2 ? "O" : "", 0xFF2B3A55, () -> xoxPlay(idx));
		}
		center(g, xoxResult, W / 2, y + 114, 0xFFFFFF55);
		button(g, 40, y + 130, 60, 16, "Yeni oyun", 0xFF2070E0, () -> {
			Arrays.fill(xox, 0);
			xoxResult = "";
		});
	}

	private void xoxPlay(int i) {
		if (xox[i] != 0 || !xoxResult.isEmpty()) {
			return;
		}
		xox[i] = 1;
		if (xoxCheck(1)) {
			xoxResult = "Kazandın!";
			return;
		}
		int move = xoxFind(2);
		if (move < 0) move = xoxFind(1);
		if (move < 0 && xox[4] == 0) move = 4;
		if (move < 0) {
			List<Integer> free = new ArrayList<>();
			for (int k = 0; k < 9; k++) {
				if (xox[k] == 0) free.add(k);
			}
			if (!free.isEmpty()) move = free.get(new Random().nextInt(free.size()));
		}
		if (move >= 0) {
			xox[move] = 2;
		}
		if (xoxCheck(2)) {
			xoxResult = "Kaybettin!";
		} else if (Arrays.stream(xox).noneMatch(v -> v == 0)) {
			xoxResult = "Berabere";
		}
	}

	private int xoxFind(int who) {
		for (int i = 0; i < 9; i++) {
			if (xox[i] == 0) {
				xox[i] = who;
				boolean win = xoxCheck(who);
				xox[i] = 0;
				if (win) return i;
			}
		}
		return -1;
	}

	private boolean xoxCheck(int who) {
		int[][] lines = {{0, 1, 2}, {3, 4, 5}, {6, 7, 8}, {0, 3, 6}, {1, 4, 7}, {2, 5, 8}, {0, 4, 8}, {2, 4, 6}};
		for (int[] l : lines) {
			if (xox[l[0]] == who && xox[l[1]] == who && xox[l[2]] == who) return true;
		}
		return false;
	}

	// ------------------------------------------------------------ Nokia 3310

	private void drawNokia(GuiGraphicsExtractor g) {
		drawCase(g, PhoneData.kase, 10, 0, W - 20, H, rgb);
		g.fill(20, 14, W - 20, 118, 0xFF8A93A8);
		g.fill(24, 24, W - 24, 108, 0xFF9DBB6A);
		center(g, "NOKIA 3310", W / 2, 14, 0xFF101A30);
		int ink = 0xFF1E2A12;
		if (broken) {
			ctrDark(g, "Ekran kırık!", 50, ink);
			ctrDark(g, "tamir et", 64, ink);
		} else if (nokiaSnake && snake != null) {
			snake.update();
			drawSnake(g, 28, 28, 6, 0xFF9DBB6A, ink, ink);
			ctrDark(g, snake.dead ? "Bitti! " + snake.score() : "Skor " + snake.score(), 98, ink);
		} else {
			ctrDark(g, time(), 30, ink);
			ctrDark(g, "1: Yılan", 48, ink);
			List<QuakeHistory.Entry> all = QuakeHistory.all();
			if (!all.isEmpty()) {
				QuakeHistory.Entry e = all.get(0);
				ctrDark(g, "Deprem:", 68, ink);
				ctrDark(g, e.seconds() < 0 ? "SALLANTI!" : EarthquakeManager.f1(e.data().magnitude())
						+ " / " + e.seconds() + " sn", 80, ink);
			} else {
				ctrDark(g, "Deprem yok", 72, ink);
			}
		}
		String[] keys = {"1", "2", "3", "4", "5", "6", "7", "8", "9", "*", "0", "#"};
		for (int i = 0; i < keys.length; i++) {
			String k = keys[i];
			button(g, 28 + (i % 3) * 30, 134 + (i / 3) * 26, 24, 18, k, 0xFF8A93A8, () -> nokiaKey(k));
		}
	}

	private void ctrDark(GuiGraphicsExtractor g, String s, int y, int argb) {
		g.text(this.font, s, W / 2 - this.font.width(s) / 2, y, argb, false);
	}

	private void nokiaKey(String k) {
		if (nokiaSnake && snake != null && !snake.dead) {
			switch (k) {
				case "2" -> snake.turn(0, -1);
				case "8" -> snake.turn(0, 1);
				case "4" -> snake.turn(-1, 0);
				case "6" -> snake.turn(1, 0);
				case "#" -> nokiaSnake = false;
				default -> { }
			}
		} else if (k.equals("1")) {
			snake = new SnakeGame(14, 11);
			nokiaSnake = true;
		} else {
			nokiaSnake = false;
		}
	}

	// ------------------------------------------------------------ yardimcilar

	private static String time() {
		return LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm"));
	}

	/** Kilif deseni (logo ve arma yok, sadece renkler). */
	private void drawCase(GuiGraphicsExtractor g, String c, int x, int y, int w, int h, int fallback) {
		switch (c) {
			case "seffaf" -> {
				g.fill(x, y, x + w, y + h, fallback);
				g.fill(x, y, x + 2, y + h, 0x90FFFFFF);
				g.fill(x + w - 2, y, x + w, y + h, 0x90FFFFFF);
			}
			case "deri" -> {
				g.fill(x, y, x + w, y + h, 0xFF7A4A28);
				for (int i = 3; i < h - 3; i += 6) {
					g.fill(x + 1, y + i, x + 2, y + i + 3, 0xFFE0C090);
					g.fill(x + w - 2, y + i, x + w - 1, y + i + 3, 0xFFE0C090);
				}
			}
			case "karbon" -> {
				g.fill(x, y, x + w, y + h, 0xFF1A1B1F);
				for (int i = 0; i < h; i += 4) {
					for (int j = (i / 4 % 2) * 4; j < w - 3; j += 8) {
						g.fill(x + j, y + i, x + j + 4, y + Math.min(h, i + 4), 0xFF33363D);
					}
				}
			}
			case "zirhli" -> {
				g.fill(x, y, x + w, y + h, 0xFF3A4A3A);
				for (int[] p : new int[][] {{x, y}, {x + w - 12, y}, {x, y + h - 12}, {x + w - 12, y + h - 12}}) {
					g.fill(p[0], p[1], p[0] + 12, p[1] + 12, 0xFF111611);
				}
			}
			case "siyah" -> g.fill(x, y, x + w, y + h, 0xFF050505);
			case "beyaz" -> g.fill(x, y, x + w, y + h, 0xFFF0F0F0);
			case "kirmizi" -> g.fill(x, y, x + w, y + h, 0xFFC81E1E);
			case "mavi" -> g.fill(x, y, x + w, y + h, 0xFF1E5AC8);
			case "pembe" -> g.fill(x, y, x + w, y + h, 0xFFE86AAE);
			case "bjk" -> stripes(g, x, y, w, h, 0xFF000000, 0xFFFFFFFF);
			case "fb" -> stripes(g, x, y, w, h, 0xFFFFE100, 0xFF0A1F5C);
			case "gs" -> halves(g, x, y, w, h, 0xFFFDB912, 0xFFA90432);
			case "ts" -> halves(g, x, y, w, h, 0xFF7A1033, 0xFF54B6E8);
			case "paint" -> PhoneData.paint.draw(g, x, y, w, h);
			case "foto" -> PhoneData.photo.draw(g, x, y, w, h);
			default -> g.fill(x, y, x + w, y + h, fallback);
		}
	}

	private static void stripes(GuiGraphicsExtractor g, int x, int y, int w, int h, int a, int b) {
		for (int i = 0; i < 7; i++) {
			g.fill(x + i * w / 7, y, x + (i + 1) * w / 7, y + h, i % 2 == 0 ? a : b);
		}
	}

	private static void halves(GuiGraphicsExtractor g, int x, int y, int w, int h, int a, int b) {
		g.fill(x, y, x + w / 2, y + h, a);
		g.fill(x + w / 2, y, x + w, y + h, b);
	}

	net.minecraft.client.gui.Font font() {
		return this.font;
	}

	void center(GuiGraphicsExtractor g, String s, int cx, int y, int argb) {
		g.text(this.font, s, cx - this.font.width(s) / 2, y, argb, false);
	}

	void hit(int x, int y, int w, int h, Runnable action) {
		hits.add(new Hit(x, y, w, h, action));
	}

	void button(GuiGraphicsExtractor g, int x, int y, int w, int h, String label, int back, Runnable action) {
		g.fill(x, y, x + w, y + h, back);
		String s = label;
		while (s.length() > 1 && this.font.width(s) > w - 2) {
			s = s.substring(0, s.length() - 1);
		}
		center(g, s, x + w / 2, y + (h - 8) / 2, 0xFFFFFFFF);
		hit(x, y, w, h, action);
	}

	// ------------------------------------------------------------ girdi

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double lx = (event.x() - ox) / scale;
		double ly = (event.y() - oy) / scale;
		if (page == Page.PAINT && !broken) {
			paintAt(lx, ly);
		}
		for (int i = hits.size() - 1; i >= 0; i--) {
			Hit h = hits.get(i);
			if (lx >= h.x() && lx < h.x() + h.w() && ly >= h.y() && ly < h.y() + h.h()) {
				h.action().run();
				return true;
			}
		}
		return super.mouseClicked(event, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
		if (page == Page.PAINT && !broken) {
			paintAt((event.x() - ox) / scale, (event.y() - oy) / scale);
			return true;
		}
		return super.mouseDragged(event, deltaX, deltaY);
	}

	@Override
	public boolean keyPressed(KeyEvent event) {
		int k = event.key();
		if (snake != null && (page == Page.SNAKE || (page == Page.NOKIA && nokiaSnake))) {
			// Ok tuslari veya WASD
			if (k == 265 || k == 87) snake.turn(0, -1);
			else if (k == 264 || k == 83) snake.turn(0, 1);
			else if (k == 263 || k == 65) snake.turn(-1, 0);
			else if (k == 262 || k == 68) snake.turn(1, 0);
			else return super.keyPressed(event);
			return true;
		}
		if (page == Page.STORE && k == 259 && !query.isEmpty()) {
			query = query.substring(0, query.length() - 1);
			return true;
		}
		if (page == Page.NOTES) {
			if (k == 259 && !PhoneData.note.isEmpty()) {
				PhoneData.note = PhoneData.note.substring(0, PhoneData.note.length() - 1);
				return true;
			}
			if (k == 257 && PhoneData.note.length() < 200) {
				PhoneData.note += "\n";
				return true;
			}
		}
		return super.keyPressed(event);
	}

	@Override
	public boolean charTyped(CharacterEvent event) {
		if (page == Page.STORE && query.length() < 12) {
			query += event.codepointAsString();
			storeDetail = null;
			listPage = 0;
			return true;
		}
		if (page == Page.NOTES && PhoneData.note.length() < 200) {
			PhoneData.note += event.codepointAsString();
			return true;
		}
		if ((page == Page.PIN || page == Page.SETPIN) && event.codepointAsString().matches("[0-9]")) {
			pinKey(event.codepointAsString());
			return true;
		}
		return super.charTyped(event);
	}

	/** Bilgisayardan resim surukleyip birakma. */
	@Override
	public void onFilesDrop(List<Path> paths) {
		if (paths.isEmpty() || broken || page == Page.PIN || page == Page.LOCK) {
			return;
		}
		Pic p = Pic.load(paths.get(0), PhoneData.photo.w, PhoneData.photo.h);
		if (p != null) {
			dropped = p;
			go(Page.PREVIEW);
		}
	}

	@Override
	public void onClose() {
		PhoneData.save();
		super.onClose();
	}
}
