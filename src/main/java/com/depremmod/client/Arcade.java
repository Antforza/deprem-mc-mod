package com.depremmod.client;

import com.depremmod.ModSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** Magazadaki cok sayida mini oyun ve arac: ortak motorlar, farkli cesitler. */
final class Arcade {
	private record Spec(String engine, int a, int b, String data) {}

	private static final Map<String, Spec> APPS = new LinkedHashMap<>();
	private static final int W = 140;
	private static final int[] HUES = {0xFFC0392B, 0xFFD35400, 0xFFB7950B, 0xFF27864A, 0xFF148F77, 0xFF2471A3,
			0xFF5B4FB0, 0xFF884EA0, 0xFFA93266, 0xFF566573, 0xFF7B5A3A, 0xFF1F618D};
	private static final Map<String, String> ART = Map.ofEntries(
			Map.entry("snake", "......../.#####../.#...#../.....#../..####../..#...../..#####./......#."),
			Map.entry("memory", "###..###/###..###/###..###/......../###..###/#.#..#.#/###..###/........"),
			Map.entry("mines", "...#..../.#.#.#../..###.../#######./..###.../.#.#.#../...#..../........"),
			Map.entry("quiz", "..####../.##..##./.....##./....##../...##.../...##.../......../...##..."),
			Map.entry("guess", "..####../.#....#./#..##..#/#.#..#.#/#.#..#.#/#..##..#/.#....#./..####.."),
			Map.entry("dice", "########/#......#/#.#..#.#/#......#/#......#/#.#..#.#/#......#/########"),
			Map.entry("hit", "..####../.#....#./#..##..#/#.####.#/#.####.#/#..##..#/.#....#./..####.."),
			Map.entry("piano", "########/#.#..#.#/#.#..#.#/#.#..#.#/#.#..#.#/#..##..#/#..##..#/########"),
			Map.entry("convert", "......../..#...../.######./..#...../.....#../.######./.....#../........"),
			Map.entry("timer", "########/.#....#./..#..#../...##.../...##.../..#..#../.#....#./########"),
			Map.entry("counter", "...##.../...##.../.######./.######./...##.../...##.../......../.######."),
			Map.entry("random", "......#./##...###/..#.#.#./...#..../...#..../..#.#.#./##...###/......#."),
			Map.entry("click", "...#..../...#..../...#.#../...#####/.#.#####/.#######/..######/...####."),
			Map.entry("metro", "...##.../..####../..#.##../..##.#../.###.##./.##..##./########/########"),
			Map.entry("lights", "##.##.##/##.##.##/......../##.##.##/##.##.##/......../##.##.##/##.##.##"),
			Map.entry("slide", "###.###./###.###./###.###./......../###.###./###.###./###.###./........"),
			Map.entry("simon", "###..###/###..###/###..###/......../......../###..###/###..###/###..###"),
			Map.entry("rps", "..####../.######./########/########/########/.######./..####../........"),
			Map.entry("hang", "######../#....#../#....#../#...###./#....#../#...#.#./#......./########"),
			Map.entry("xox", "#.#..##./.#..#..#/#.#..##./......../.##..#.#/#..#..#./.##..#.#/........"));

	private static final String CAPITALS_EU = "Fransa=Paris,Almanya=Berlin,İtalya=Roma,İspanya=Madrid,Portekiz=Lizbon,"
			+ "Yunanistan=Atina,Bulgaristan=Sofya,Romanya=Bükreş,Polonya=Varşova,Avusturya=Viyana,Belçika=Brüksel,"
			+ "Hollanda=Amsterdam,Norveç=Oslo,İsveç=Stockholm,Finlandiya=Helsinki,Macaristan=Budapeşte,Sırbistan=Belgrad";
	private static final String CAPITALS_AS = "Türkiye=Ankara,Japonya=Tokyo,Çin=Pekin,Güney Kore=Seul,İran=Tahran,"
			+ "Irak=Bağdat,Azerbaycan=Bakü,Gürcistan=Tiflis,Tayland=Bangkok,Vietnam=Hanoi,Pakistan=İslamabad,"
			+ "Katar=Doha,Özbekistan=Taşkent,Moğolistan=Ulanbator";
	private static final String CAPITALS_AF = "Mısır=Kahire,Fas=Rabat,Tunus=Tunus,Cezayir=Cezayir,Kenya=Nairobi,"
			+ "Gana=Akra,Senegal=Dakar,Etiyopya=Addis Ababa,Sudan=Hartum,Libya=Trablus,Somali=Mogadişu";
	private static final String CAPITALS_AM = "ABD=Washington,Kanada=Ottawa,Meksika=Meksiko,Küba=Havana,Brezilya=Brasilia,"
			+ "Arjantin=Buenos Aires,Şili=Santiago,Peru=Lima,Kolombiya=Bogota,Venezuela=Karakas,Uruguay=Montevideo";
	private static final String PLATES = "Adana,Adıyaman,Afyon,Ağrı,Amasya,Ankara,Antalya,Artvin,Aydın,Balıkesir,Bilecik,"
			+ "Bingöl,Bitlis,Bolu,Burdur,Bursa,Çanakkale,Çankırı,Çorum,Denizli,Diyarbakır,Edirne,Elazığ,Erzincan,Erzurum,"
			+ "Eskişehir,Gaziantep,Giresun,Gümüşhane,Hakkari,Hatay,Isparta,Mersin,İstanbul,İzmir,Kars,Kastamonu,Kayseri,"
			+ "Kırklareli,Kırşehir,Kocaeli,Konya,Kütahya,Malatya,Manisa,K.Maraş,Mardin,Muğla,Muş,Nevşehir,Niğde,Ordu,Rize,"
			+ "Sakarya,Samsun,Siirt,Sinop,Sivas,Tekirdağ,Tokat,Trabzon,Tunceli,Şanlıurfa,Uşak,Van,Yozgat,Zonguldak,Aksaray,"
			+ "Bayburt,Karaman,Kırıkkale,Batman,Şırnak,Bartın,Ardahan,Iğdır,Yalova,Karabük,Kilis,Osmaniye,Düzce";
	private static final String[][] ENGLISH = {
			{"Hayvanlar", "kedi=cat,köpek=dog,kuş=bird,balık=fish,at=horse,inek=cow,koyun=sheep,aslan=lion,ayı=bear,tavşan=rabbit,fil=elephant,yılan=snake"},
			{"Renkler", "kırmızı=red,mavi=blue,yeşil=green,sarı=yellow,siyah=black,beyaz=white,mor=purple,turuncu=orange,pembe=pink,gri=gray,kahverengi=brown"},
			{"Yiyecek", "elma=apple,ekmek=bread,süt=milk,su=water,peynir=cheese,yumurta=egg,et=meat,pirinç=rice,muz=banana,üzüm=grape,çorba=soup"},
			{"Okul", "kalem=pencil,kitap=book,defter=notebook,silgi=eraser,sıra=desk,öğretmen=teacher,sınıf=classroom,cetvel=ruler,tahta=board,ders=lesson"},
			{"Ev", "kapı=door,pencere=window,masa=table,sandalye=chair,yatak=bed,mutfak=kitchen,ayna=mirror,halı=carpet,lamba=lamp,bahçe=garden"},
			{"Vücut", "baş=head,el=hand,ayak=foot,göz=eye,kulak=ear,burun=nose,ağız=mouth,saç=hair,diş=tooth,kol=arm,bacak=leg"}};
	private static final String[][] HANG = {
			{"Hayvan", "KEDI,KÖPEK,ASLAN,KAPLAN,ZÜRAFA,MAYMUN,PENGUEN,YUNUS,KARINCA,KELEBEK"},
			{"Meyve", "ELMA,ARMUT,KIRAZ,ÇİLEK,KARPUZ,KAVUN,PORTAKAL,ŞEFTALİ,İNCİR,KAYISI"},
			{"Şehir", "ANKARA,İSTANBUL,İZMİR,TRABZON,KONYA,BURSA,ADANA,ANTALYA,SAMSUN,ERZURUM"},
			{"Eşya", "MASA,SANDALYE,TELEFON,BARDAK,KALEM,DEFTER,YASTIK,ŞEMSİYE,ANAHTAR,DOLAP"}};
	private static final String LETTERS = "ABCÇDEFGĞHIİJKLMNOÖPRSŞTUÜVYZ";

	private static int count;

	private static void add(String name, String engine, int a, int b, String data, String kind, String about) {
		APPS.put(name, new Spec(engine, a, b, data));
		AppIcons.extra(name, HUES[count++ % HUES.length], 0xFFFFFFFF, ART.get(engine), kind, about);
	}

	static void register() {
		if (!APPS.isEmpty()) {
			return;
		}
		String game = "Oyun";
		String tool = "Araç";
		add("Yılan Hızlı", "snake", 18, 100, "", game, "Daha hızlı yılan.");
		add("Yılan Yavaş", "snake", 18, 280, "", game, "Rahat yılan.");
		add("Yılan Duvarlı", "snake", 18, 180, "wall", game, "Duvara çarpma!");
		add("Yılan Mini", "snake", 11, 200, "wall", game, "Küçük alan.");
		add("Yılan Dev", "snake", 27, 140, "", game, "Kocaman alan.");
		String[][] themes = {{"Renk", "renk"}, {"Sayı", "sayi"}, {"Harf", "harf"}};
		for (String[] t : themes) {
			for (int n : new int[] {8, 12, 16, 24}) {
				add("Eşleştir " + t[0] + " " + n, "memory", n, 0, t[1], game, n + " kartlık hafıza oyunu.");
			}
		}
		int[][] mines = {{6, 4}, {6, 7}, {6, 10}, {8, 8}, {8, 13}, {8, 16}, {8, 20}, {8, 26}};
		for (int[] m : mines) {
			add("Mayın " + m[0] + "x" + m[0] + " " + m[1], "mines", m[0], m[1], "", game, m[1] + " mayınlı tarla.");
		}
		String[][] ops = {{"Toplama", "+"}, {"Çıkarma", "-"}, {"Çarpma", "*"}, {"Bölme", "/"}, {"Karışık İşlem", "?"}};
		String[] levels = {"Kolay", "Orta", "Zor"};
		for (String[] op : ops) {
			for (int l = 0; l < 3; l++) {
				add(op[0] + " " + levels[l], "quiz", l + 1, 0, "math" + op[1], game, "Matematik yarışması.");
			}
		}
		for (int i = 2; i <= 12; i++) {
			add(i + " Çarpım", "quiz", i, 0, "table", game, i + " çarpım tablosu.");
		}
		add("Avrupa Başkent", "quiz", 0, 0, "map:" + CAPITALS_EU, game, "Başkentleri bil.");
		add("Asya Başkent", "quiz", 0, 0, "map:" + CAPITALS_AS, game, "Başkentleri bil.");
		add("Afrika Başkent", "quiz", 0, 0, "map:" + CAPITALS_AF, game, "Başkentleri bil.");
		add("Amerika Başkent", "quiz", 0, 0, "map:" + CAPITALS_AM, game, "Başkentleri bil.");
		add("Dünya Başkent", "quiz", 0, 0, "map:" + CAPITALS_EU + "," + CAPITALS_AS + "," + CAPITALS_AF + "," + CAPITALS_AM,
				game, "Karışık başkentler.");
		add("Plaka Bilgisi", "quiz", 0, 0, "plate", game, "Plaka hangi ilin?");
		for (String[] e : ENGLISH) {
			add("İngilizce " + e[0], "quiz", 0, 0, "map:" + e[1], game, "Kelimenin İngilizcesi.");
		}
		for (int max : new int[] {10, 50, 200, 500, 1000}) {
			add("Sayı Avı " + max, "guess", max, 0, "", game, "1-" + max + " arası sayıyı bul.");
		}
		for (int[] d : new int[][] {{4, 1}, {4, 2}, {8, 1}, {8, 2}, {10, 1}, {12, 1}, {20, 1}, {20, 2}}) {
			add(d[1] + " Zar D" + d[0], "dice", d[0], d[1], "", game, d[0] + " yüzlü zar.");
		}
		for (int n : new int[] {3, 4}) {
			add("Köstebek " + n + "x" + n + " Kolay", "hit", n, 1300, "", game, "Yananı yakala.");
			add("Köstebek " + n + "x" + n + " Orta", "hit", n, 900, "", game, "Yananı yakala.");
			add("Köstebek " + n + "x" + n + " Zor", "hit", n, 600, "", game, "Yananı yakala.");
		}
		add("Piyano Minör", "piano", 0, 0, "0,2,3,5,7,8,10,12", tool, "La minör dizisi.");
		add("Piyano Pentatonik", "piano", 0, 0, "0,2,4,7,9,12", tool, "Beş notalı.");
		add("Piyano Blues", "piano", 0, 0, "0,3,5,6,7,10,12", tool, "Blues dizisi.");
		add("Ksilofon", "piano", 0, 0, "0,2,4,5,7,9,11,12", tool, "Renkli ksilofon.");
		add("Kromatik", "piano", 0, 0, "0,1,2,3,4,5,6,7,8,9,10,11", tool, "On iki nota.");
		String[] conv = {"m|ft|3.28084|0", "km|mil|0.621371|0", "cm|inç|0.393701|0", "kg|lb|2.20462|0", "g|ons|0.035274|0",
				"°C|°F|1.8|32", "L|galon|0.264172|0", "km/s|mph|0.621371|0", "saat|dk|60|0", "gün|saat|24|0",
				"hafta|gün|7|0", "GB|MB|1024|0"};
		for (String c : conv) {
			String[] p = c.split("\\|");
			add(p[0] + " - " + p[1], "convert", 0, 0, c, tool, "Birim çevirici.");
		}
		for (int m : new int[] {1, 2, 3, 5, 10, 15, 30, 60}) {
			add(m + " dk Zamanlayıcı", "timer", m, 0, "", tool, m + " dakikadan geri sayar.");
		}
		for (String c : new String[] {"Su Bardağı", "Gol", "Kitap Sayfası", "Tur", "Puan", "Gün"}) {
			add(c + " Sayacı", "counter", 0, 0, c, tool, c + " say.");
		}
		add("Yazı Tura", "random", 0, 0, "coin", tool, "Yazı mı tura mı?");
		add("Evet Hayır", "random", 0, 0, "yesno", tool, "Karar veremedin mi?");
		add("Çekiliş 49", "random", 0, 0, "lotto", tool, "Altı sayı çek.");
		add("Renk Seçici", "random", 0, 0, "color", tool, "Rastgele renk.");
		add("Sayı Çek 100", "random", 0, 0, "num", tool, "1-100 arası.");
		add("Kart Çek", "random", 0, 0, "card", tool, "İskambil kartı.");
		for (String c : new String[] {"Elmas", "Zümrüt", "Altın", "Demir", "Yıldız", "Kurabiye"}) {
			add(c + " Tıkla", "click", 0, 0, c, game, "Tıkla, yükselt.");
		}
		for (int bpm : new int[] {60, 90, 120, 160}) {
			add("Metronom " + bpm, "metro", bpm, 0, "", tool, bpm + " vuruş/dk.");
		}
		for (int n : new int[] {3, 4, 5}) {
			add("Işık Söndür " + n, "lights", n, 0, "", game, "Bütün ışıkları söndür.");
		}
		add("Kaydır 3x3", "slide", 3, 0, "", game, "Sayıları sırala.");
		add("Kaydır 4x4", "slide", 4, 0, "", game, "Sayıları sırala.");
		add("Renk Sırası", "simon", 700, 0, "", game, "Sırayı tekrar et.");
		add("Renk Sırası Hızlı", "simon", 420, 0, "", game, "Sırayı tekrar et.");
		add("Renk Sırası Uzman", "simon", 260, 0, "", game, "Sırayı tekrar et.");
		add("Taş Kağıt Makas", "rps", 0, 0, "", game, "Telefona karşı.");
		for (int i = 0; i < HANG.length; i++) {
			add("Asmaca " + HANG[i][0], "hang", i, 0, "", game, "Kelimeyi bul.");
		}
		add("XOX İki Kişilik", "xox", 3, 0, "", game, "Arkadaşınla oyna.");
		add("XOX 4x4", "xox", 4, 0, "", game, "Dört tane diz.");
	}

	static boolean has(String name) {
		return APPS.containsKey(name);
	}

	// ------------------------------------------------------------ durum

	private final PhoneScreen s;
	private final Random rng = new Random();
	private int[] grid = new int[64];
	private boolean[] flags = new boolean[64];
	private int score;
	private int best;
	private int first = -1;
	private int second = -1;
	private int value;
	private int target;
	private long at;
	private boolean over;
	private boolean running;
	private String text = "";
	private String question = "";
	private String[] options = new String[4];
	private int answer;
	private final List<Integer> sequence = new ArrayList<>();
	private SnakeGame snake;
	private String word = "";

	Arcade(PhoneScreen screen) {
		this.s = screen;
	}

	void reset(String app) {
		Spec spec = APPS.get(app);
		grid = new int[64];
		flags = new boolean[64];
		score = 0;
		first = second = -1;
		value = 0;
		at = 0;
		over = false;
		running = false;
		text = "";
		sequence.clear();
		switch (spec.engine()) {
			case "snake" -> {
				snake = new SnakeGame(spec.a(), spec.a() > 20 ? 30 : spec.a() < 14 ? 11 : 20);
				snake.speed = spec.b();
				snake.walls = spec.data().equals("wall");
			}
			case "memory" -> {
				List<Integer> cards = new ArrayList<>();
				for (int i = 0; i < spec.a(); i++) cards.add(i / 2);
				Collections.shuffle(cards, rng);
				for (int i = 0; i < spec.a(); i++) grid[i] = cards.get(i);
			}
			case "mines" -> {
				for (int placed = 0; placed < spec.b(); ) {
					int i = rng.nextInt(spec.a() * spec.a());
					if (grid[i] == 0) {
						grid[i] = 1;
						placed++;
					}
				}
			}
			case "quiz" -> ask(spec);
			case "guess" -> {
				target = 1 + rng.nextInt(spec.a());
				value = spec.a() / 2;
				text = "Sayı tuttum";
			}
			case "timer" -> value = spec.a() * 60;
			case "lights" -> {
				for (int k = 0; k < spec.a() * spec.a(); k++) {
					toggle(rng.nextInt(spec.a() * spec.a()), spec.a());
				}
			}
			case "slide" -> {
				int cells = spec.a() * spec.a();
				for (int i = 0; i < cells; i++) grid[i] = (i + 1) % cells;
				int empty = cells - 1;
				// Gecerli hamlelerle karistir: her zaman cozulebilir
				for (int k = 0; k < 300; k++) {
					int n = neighbor(empty, spec.a(), rng.nextInt(4));
					if (n >= 0) {
						grid[empty] = grid[n];
						grid[n] = 0;
						empty = n;
					}
				}
			}
			case "hang" -> {
				String[] words = HANG[spec.a()][1].split(",");
				word = words[rng.nextInt(words.length)];
			}
			default -> { }
		}
	}

	private static int neighbor(int i, int n, int dir) {
		int x = i % n + (dir == 0 ? 1 : dir == 1 ? -1 : 0);
		int y = i / n + (dir == 2 ? 1 : dir == 3 ? -1 : 0);
		return x >= 0 && x < n && y >= 0 && y < n ? y * n + x : -1;
	}

	private void toggle(int i, int n) {
		grid[i] ^= 1;
		for (int d = 0; d < 4; d++) {
			int j = neighbor(i, n, d);
			if (j >= 0) grid[j] ^= 1;
		}
	}

	private void ask(Spec spec) {
		List<String> wrong = new ArrayList<>();
		String right;
		String data = spec.data();
		if (data.startsWith("math") || data.equals("table")) {
			int x;
			int y;
			int result;
			char op = data.equals("table") ? '*' : data.charAt(4);
			if (op == '?') op = "+-*/".charAt(rng.nextInt(4));
			int max = spec.a() == 1 ? 10 : spec.a() == 2 ? 50 : 200;
			if (data.equals("table")) {
				x = spec.a();
				y = 1 + rng.nextInt(10);
				result = x * y;
			} else if (op == '*') {
				x = 2 + rng.nextInt(spec.a() * 6);
				y = 2 + rng.nextInt(spec.a() * 5);
				result = x * y;
			} else if (op == '/') {
				y = 2 + rng.nextInt(spec.a() * 5);
				result = 2 + rng.nextInt(spec.a() * 6);
				x = y * result;
			} else {
				x = 1 + rng.nextInt(max);
				y = 1 + rng.nextInt(max);
				if (op == '-' && y > x) {
					int t = x;
					x = y;
					y = t;
				}
				result = op == '+' ? x + y : x - y;
			}
			question = x + " " + (op == '*' ? "x" : String.valueOf(op)) + " " + y + " = ?";
			right = Integer.toString(result);
			while (wrong.size() < 3) {
				String w = Integer.toString(Math.max(0, result + rng.nextInt(21) - 10));
				if (!w.equals(right) && !wrong.contains(w)) wrong.add(w);
			}
		} else if (data.equals("plate")) {
			String[] cities = PLATES.split(",");
			int k = rng.nextInt(cities.length);
			question = "Plaka " + (k + 1) + "?";
			right = cities[k];
			while (wrong.size() < 3) {
				String w = cities[rng.nextInt(cities.length)];
				if (!w.equals(right) && !wrong.contains(w)) wrong.add(w);
			}
		} else {
			String[] pairs = data.substring(4).split(",");
			String[] pick = pairs[rng.nextInt(pairs.length)].split("=");
			question = pick[0] + "?";
			right = pick[1];
			while (wrong.size() < 3) {
				String w = pairs[rng.nextInt(pairs.length)].split("=")[1];
				if (!w.equals(right) && !wrong.contains(w)) wrong.add(w);
			}
		}
		answer = rng.nextInt(4);
		for (int i = 0, k = 0; i < 4; i++) {
			options[i] = i == answer ? right : wrong.get(k++);
		}
	}

	private void sound(float pitch) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player != null) {
			mc.player.playSound(ModSounds.NOTA, 0.8F, pitch);
		}
	}

	private void msg(GuiGraphicsExtractor g, String m, int y) {
		s.center(g, m, W / 2, y, 0xFFFFFF55);
	}

	private void again(GuiGraphicsExtractor g, String app, int y) {
		s.button(g, 35, y, 70, 16, "Yeni oyun", 0xFF2070E0, () -> reset(app));
	}

	void draw(String app, GuiGraphicsExtractor g, int y) {
		Spec spec = APPS.get(app);
		s.center(g, app, W / 2, y, 0xFFFFFFFF);
		long now = System.currentTimeMillis();
		switch (spec.engine()) {
			case "snake" -> snake(g, app, y);
			case "memory" -> memory(g, app, spec, y, now);
			case "mines" -> mines(g, app, spec, y);
			case "quiz" -> quiz(g, spec, y);
			case "guess" -> guess(g, app, spec, y);
			case "dice" -> dice(g, spec, y);
			case "hit" -> hit(g, app, spec, y, now);
			case "piano" -> piano(g, spec, y);
			case "convert" -> convert(g, spec, y);
			case "timer" -> timer(g, app, spec, y, now);
			case "counter" -> counter(g, spec, y);
			case "random" -> random(g, spec, y);
			case "click" -> clicker(g, app, spec, y);
			case "metro" -> metronome(g, spec, y, now);
			case "lights" -> lights(g, app, spec, y);
			case "slide" -> slide(g, app, spec, y);
			case "simon" -> simon(g, app, spec, y, now);
			case "rps" -> rps(g, y);
			case "hang" -> hang(g, app, spec, y);
			case "xox" -> xox(g, app, spec, y);
			default -> { }
		}
	}

	private void snake(GuiGraphicsExtractor g, String app, int y) {
		snake.update();
		int cell = Math.min(110 / snake.h, 120 / snake.w);
		int x = (W - snake.w * cell) / 2;
		int top = y + 22;
		g.fill(x - 1, top - 1, x + snake.w * cell + 1, top + snake.h * cell + 1, snake.walls ? 0xFFC05030 : 0xFF204020);
		g.fill(x, top, x + snake.w * cell, top + snake.h * cell, 0xFF102810);
		for (int[] p : snake.body) {
			g.fill(x + p[0] * cell, top + p[1] * cell, x + (p[0] + 1) * cell - 1, top + (p[1] + 1) * cell - 1, 0xFF55DD55);
		}
		g.fill(x + snake.food[0] * cell, top + snake.food[1] * cell,
				x + (snake.food[0] + 1) * cell - 1, top + (snake.food[1] + 1) * cell - 1, 0xFFFF5555);
		msg(g, (snake.dead ? "Bitti! " : "Skor: ") + snake.score(), y + 11);
		s.button(g, 58, y + 136, 24, 15, "▲", 0xFF2B3A55, () -> snake.turn(0, -1));
		s.button(g, 30, y + 153, 24, 15, "◀", 0xFF2B3A55, () -> snake.turn(-1, 0));
		s.button(g, 58, y + 153, 24, 15, "▼", 0xFF2B3A55, () -> snake.turn(0, 1));
		s.button(g, 86, y + 153, 24, 15, "▶", 0xFF2B3A55, () -> snake.turn(1, 0));
		if (snake.dead) {
			again(g, app, y + 60);
		}
	}

	private void memory(GuiGraphicsExtractor g, String app, Spec spec, int y, long now) {
		int[] colors = {0xFFE03030, 0xFF30B040, 0xFF3070E0, 0xFFFFD020, 0xFFE060B0, 0xFF30D0D0, 0xFFFF8020, 0xFFFFFFFF,
				0xFF8040E0, 0xFF909090, 0xFF805030, 0xFFB0E040};
		if (second >= 0 && now > at) first = second = -1;
		int cols = spec.a() >= 24 ? 6 : 4;
		int size = cols == 6 ? 19 : 27;
		int x0 = (W - cols * (size + 2)) / 2;
		for (int i = 0; i < spec.a(); i++) {
			int idx = i;
			boolean shown = flags[i] || i == first || i == second;
			String label = !shown ? "" : spec.data().equals("sayi") ? Integer.toString(grid[i] + 1)
					: spec.data().equals("harf") ? LETTERS.substring(grid[i], grid[i] + 1) : "";
			int back = !shown ? 0xFF2B3A55 : spec.data().equals("renk") ? colors[grid[i] % colors.length] : 0xFF209050;
			s.button(g, x0 + (i % cols) * (size + 2), y + 14 + (i / cols) * (size + 2), size, size, label, back, () -> {
				if (flags[idx] || idx == first || second >= 0) return;
				if (first < 0) {
					first = idx;
					return;
				}
				score++;
				if (grid[first] == grid[idx]) {
					flags[first] = flags[idx] = true;
					first = -1;
				} else {
					second = idx;
					at = System.currentTimeMillis() + 700L;
				}
			});
		}
		boolean done = true;
		for (int i = 0; i < spec.a(); i++) done &= flags[i];
		msg(g, done ? "Bitti! " + score + " hamle" : "Hamle: " + score, y + 134);
		again(g, app, y + 150);
	}

	private void mines(GuiGraphicsExtractor g, String app, Spec spec, int y) {
		int n = spec.a();
		int size = n == 6 ? 19 : 15;
		int x0 = (W - n * size) / 2;
		int opened = 0;
		for (int i = 0; i < n * n; i++) {
			if (flags[i]) opened++;
		}
		boolean won = !over && opened == n * n - spec.b();
		for (int i = 0; i < n * n; i++) {
			int idx = i;
			int near = 0;
			for (int dy = -1; dy <= 1; dy++) {
				for (int dx = -1; dx <= 1; dx++) {
					int x = i % n + dx;
					int r = i / n + dy;
					if (x >= 0 && x < n && r >= 0 && r < n && grid[r * n + x] == 1) near++;
				}
			}
			String label = over && grid[i] == 1 ? "*" : flags[i] && near > 0 ? Integer.toString(near) : "";
			int back = over && grid[i] == 1 ? 0xFFB02828 : flags[i] ? 0xFF1A2744 : 0xFF6A7690;
			s.button(g, x0 + (i % n) * size, y + 14 + (i / n) * size, size - 1, size - 1, label, back, () -> {
				if (over || won) return;
				if (grid[idx] == 1) over = true;
				else flags[idx] = true;
			});
		}
		msg(g, over ? "Patladın!" : won ? "Kazandın!" : spec.b() + " mayın", y + 138);
		again(g, app, y + 152);
	}

	private void quiz(GuiGraphicsExtractor g, Spec spec, int y) {
		g.fill(10, y + 16, W - 10, y + 44, 0xFF1A2744);
		s.center(g, question, W / 2, y + 26, 0xFFFFFFFF);
		for (int i = 0; i < 4; i++) {
			int idx = i;
			s.button(g, 14, y + 50 + i * 22, W - 28, 18, options[i], 0xFF2B3A55, () -> {
				if (idx == answer) {
					score++;
					best = Math.max(best, score);
					text = "Doğru!";
					sound(1.6F);
				} else {
					text = "Yanlış: " + options[answer];
					score = 0;
					sound(0.6F);
				}
				ask(spec);
			});
		}
		msg(g, text, y + 142);
		s.center(g, "Seri: " + score + "  En iyi: " + best, W / 2, y + 156, 0xFF9FB3D1);
	}

	private void guess(GuiGraphicsExtractor g, String app, Spec spec, int y) {
		msg(g, text, y + 20);
		s.center(g, Integer.toString(value), W / 2, y + 40, 0xFFFFFFFF);
		int big = Math.max(10, spec.a() / 10);
		int[] steps = {-big, -1, 1, big};
		for (int i = 0; i < 4; i++) {
			int step = steps[i];
			s.button(g, 12 + i * 29, y + 58, 27, 18, (step > 0 ? "+" : "") + step, 0xFF2B3A55,
					() -> value = Math.max(1, Math.min(spec.a(), value + step)));
		}
		s.button(g, 30, y + 86, 80, 20, "Tahmin et", 0xFF209050, () -> {
			score++;
			text = value == target ? "Bildin! " + score + " deneme" : value < target ? "Daha büyük" : "Daha küçük";
		});
		again(g, app, y + 116);
	}

	private void dice(GuiGraphicsExtractor g, Spec spec, int y) {
		int n = spec.b();
		for (int i = 0; i < n; i++) {
			int x = W / 2 - n * 24 + i * 48 + 4;
			g.fill(x, y + 30, x + 40, y + 70, 0xFFFFFFFF);
			s.center(g, grid[i] == 0 ? "?" : Integer.toString(grid[i]), x + 20, y + 46, 0xFF111111);
		}
		int total = grid[0] + grid[1];
		msg(g, "D" + spec.a() + "  Toplam: " + total, y + 84);
		s.button(g, 30, y + 104, 80, 22, "Zar at", 0xFF209050, () -> {
			for (int i = 0; i < n; i++) grid[i] = 1 + rng.nextInt(spec.a());
			sound(1.2F);
		});
	}

	private void hit(GuiGraphicsExtractor g, String app, Spec spec, int y, long now) {
		int n = spec.a();
		int size = n == 3 ? 34 : 26;
		int x0 = (W - n * size) / 2;
		if (running && now > at) {
			value = rng.nextInt(n * n);
			at = now + spec.b();
			if (++second >= 20) {
				running = false;
				over = true;
				best = Math.max(best, score);
			}
		}
		for (int i = 0; i < n * n; i++) {
			int idx = i;
			s.button(g, x0 + (i % n) * size, y + 14 + (i / n) * size, size - 2, size - 2, "",
					running && i == value ? 0xFFE0A020 : 0xFF2B3A55, () -> {
						if (running && idx == value) {
							score++;
							value = -1;
							sound(1.8F);
						}
					});
		}
		msg(g, over ? "Bitti! " + score + "/19  En iyi " + best : "Skor: " + score, y + 122);
		if (!running) {
			s.button(g, 35, y + 140, 70, 18, "Başla", 0xFF209050, () -> {
				reset(app);
				running = true;
				second = 0;
				value = -1;
			});
		}
	}

	private void piano(GuiGraphicsExtractor g, Spec spec, int y) {
		String[] steps = spec.data().split(",");
		int[] colors = {0xFFE74C3C, 0xFFE67E22, 0xFFF1C40F, 0xFF2ECC71, 0xFF1ABC9C, 0xFF3498DB, 0xFF9B59B6, 0xFFE91E63};
		int width = 124 / steps.length;
		for (int i = 0; i < steps.length; i++) {
			float pitch = (float) Math.pow(2.0, Integer.parseInt(steps[i]) / 12.0);
			int x = (W - width * steps.length) / 2 + i * width;
			int height = 120 - i * 4;
			g.fill(x, y + 20, x + width - 1, y + 20 + height, colors[i % colors.length]);
			s.hit(x, y + 20, width - 1, height, () -> sound(pitch));
		}
	}

	private void convert(GuiGraphicsExtractor g, Spec spec, int y) {
		String[] p = spec.data().split("\\|");
		double factor = Double.parseDouble(p[2]);
		double offset = Double.parseDouble(p[3]);
		double in = value;
		msg(g, value + " " + p[0], y + 24);
		s.center(g, "=", W / 2, y + 40, 0xFF9FB3D1);
		msg(g, String.format("%.3f", in * factor + offset).replace(',', '.') + " " + p[1], y + 56);
		int[] steps = {-100, -10, -1, 1, 10, 100};
		for (int i = 0; i < 6; i++) {
			int step = steps[i];
			s.button(g, 14 + (i % 3) * 38, y + 82 + (i / 3) * 24, 36, 20, (step > 0 ? "+" : "") + step, 0xFF2B3A55,
					() -> value += step);
		}
		s.button(g, 40, y + 136, 60, 16, "Sıfırla", 0xFF602030, () -> value = 0);
	}

	private void timer(GuiGraphicsExtractor g, String app, Spec spec, int y, long now) {
		long left = running ? Math.max(0, (at - now + 999) / 1000) : value;
		if (running && left == 0) {
			running = false;
			over = true;
			value = 0;
			sound(2.0F);
		}
		msg(g, String.format("%02d:%02d", left / 60, left % 60), y + 44);
		if (over) msg(g, "Süre doldu!", y + 64);
		s.button(g, 20, y + 90, 46, 18, running ? "Dur" : "Başla", 0xFF209050, () -> {
			long t = System.currentTimeMillis();
			if (running) {
				value = (int) Math.max(0, (at - t + 999) / 1000);
				running = false;
			} else if (value > 0) {
				at = t + value * 1000L;
				running = true;
			}
		});
		s.button(g, 74, y + 90, 46, 18, "Sıfırla", 0xFF602030, () -> reset(app));
	}

	private void counter(GuiGraphicsExtractor g, Spec spec, int y) {
		s.center(g, spec.data(), W / 2, y + 20, 0xFF9FB3D1);
		msg(g, Integer.toString(value), y + 40);
		s.button(g, 20, y + 60, 100, 40, "+1", 0xFF209050, () -> value++);
		s.button(g, 20, y + 108, 46, 18, "-1", 0xFF2B3A55, () -> value = Math.max(0, value - 1));
		s.button(g, 74, y + 108, 46, 18, "Sıfırla", 0xFF602030, () -> value = 0);
	}

	private void random(GuiGraphicsExtractor g, Spec spec, int y) {
		if (spec.data().equals("color")) {
			g.fill(30, y + 20, W - 30, y + 80, 0xFF000000 | value);
		}
		msg(g, text, y + 88);
		s.button(g, 30, y + 110, 80, 22, "Çek", 0xFF2070E0, () -> {
			switch (spec.data()) {
				case "coin" -> text = rng.nextBoolean() ? "Yazı" : "Tura";
				case "yesno" -> text = rng.nextBoolean() ? "Evet!" : "Hayır!";
				case "num" -> text = Integer.toString(1 + rng.nextInt(100));
				case "card" -> text = new String[] {"Maça", "Kupa", "Karo", "Sinek"}[rng.nextInt(4)] + " "
						+ new String[] {"As", "2", "3", "4", "5", "6", "7", "8", "9", "10", "Vale", "Kız", "Papaz"}[rng.nextInt(13)];
				case "color" -> {
					value = rng.nextInt(0xFFFFFF);
					text = "#" + String.format("%06X", value);
				}
				default -> {
					List<Integer> numbers = new ArrayList<>();
					for (int i = 1; i <= 49; i++) numbers.add(i);
					Collections.shuffle(numbers, rng);
					List<Integer> six = new ArrayList<>(numbers.subList(0, 6));
					Collections.sort(six);
					text = six.toString().replace("[", "").replace("]", "");
				}
			}
			sound(1.3F);
		});
	}

	private void clicker(GuiGraphicsExtractor g, String app, Spec spec, int y) {
		msg(g, score + " " + spec.data(), y + 18);
		int power = 1 + value;
		int cost = 20 + value * value * 15;
		s.button(g, 30, y + 34, 80, 70, spec.data(), HUES[Math.floorMod(app.hashCode(), HUES.length)], () -> {
			score += power;
			sound(1.0F + (score % 8) * 0.1F);
		});
		s.center(g, "Tık gücü: " + power, W / 2, y + 112, 0xFF9FB3D1);
		s.button(g, 20, y + 128, 100, 20, "Yükselt: " + cost, score >= cost ? 0xFF209050 : 0xFF444A55, () -> {
			if (score >= cost) {
				score -= cost;
				value++;
			}
		});
	}

	private void metronome(GuiGraphicsExtractor g, Spec spec, int y, long now) {
		if (running && now >= at) {
			at = now + 60000L / spec.a();
			sound(value++ % 4 == 0 ? 2.0F : 1.2F);
		}
		int beat = (value + 3) % 4;
		for (int i = 0; i < 4; i++) {
			g.fill(24 + i * 25, y + 40, 40 + i * 25, y + 56, running && i == beat ? 0xFFFFFF55 : 0xFF2B3A55);
		}
		msg(g, spec.a() + " BPM", y + 70);
		s.button(g, 35, y + 96, 70, 22, running ? "Dur" : "Başla", 0xFF209050, () -> {
			running = !running;
			value = 0;
			at = 0;
		});
	}

	private void lights(GuiGraphicsExtractor g, String app, Spec spec, int y) {
		int n = spec.a();
		int size = 110 / n;
		int x0 = (W - n * size) / 2;
		boolean done = true;
		for (int i = 0; i < n * n; i++) done &= grid[i] == 0;
		boolean solved = done;
		for (int i = 0; i < n * n; i++) {
			int idx = i;
			s.button(g, x0 + (i % n) * size, y + 16 + (i / n) * size, size - 2, size - 2, "",
					grid[i] == 1 ? 0xFFFFE060 : 0xFF2B3A55, () -> {
						if (!solved) {
							toggle(idx, n);
							score++;
						}
					});
		}
		msg(g, solved ? "Söndü! " + score + " hamle" : "Hamle: " + score, y + 132);
		again(g, app, y + 148);
	}

	private void slide(GuiGraphicsExtractor g, String app, Spec spec, int y) {
		int n = spec.a();
		int size = 112 / n;
		int x0 = (W - n * size) / 2;
		boolean done = true;
		for (int i = 0; i < n * n - 1; i++) done &= grid[i] == i + 1;
		boolean solved = done;
		for (int i = 0; i < n * n; i++) {
			int idx = i;
			s.button(g, x0 + (i % n) * size, y + 16 + (i / n) * size, size - 2, size - 2,
					grid[i] == 0 ? "" : Integer.toString(grid[i]), grid[i] == 0 ? 0xFF0B1424 : 0xFF2470C0, () -> {
						if (solved) return;
						for (int d = 0; d < 4; d++) {
							int j = neighbor(idx, n, d);
							if (j >= 0 && grid[j] == 0) {
								grid[j] = grid[idx];
								grid[idx] = 0;
								score++;
								break;
							}
						}
					});
		}
		msg(g, solved ? "Çözdün! " + score + " hamle" : "Hamle: " + score, y + 134);
		again(g, app, y + 150);
	}

	private void simon(GuiGraphicsExtractor g, String app, Spec spec, int y, long now) {
		int[] dim = {0xFF701818, 0xFF186028, 0xFF183070, 0xFF706018};
		int[] lit = {0xFFFF4040, 0xFF40FF70, 0xFF4080FF, 0xFFFFE040};
		int shown = -1;
		if (running) {
			// Sirayi goster
			long step = (now - at) / spec.a();
			if (step >= sequence.size()) {
				running = false;
				value = 0;
			} else if ((now - at) % spec.a() > spec.a() / 4) {
				shown = sequence.get((int) step);
			}
		}
		for (int i = 0; i < 4; i++) {
			int idx = i;
			s.button(g, 16 + (i % 2) * 56, y + 14 + (i / 2) * 56, 52, 52, "", shown == i ? lit[i] : dim[i], () -> {
				if (running || over || sequence.isEmpty()) return;
				sound(0.8F + idx * 0.25F);
				if (sequence.get(value) != idx) {
					over = true;
					return;
				}
				if (++value == sequence.size()) {
					score = sequence.size();
					nextRound();
				}
			});
		}
		msg(g, over ? "Bitti! Skor " + score : running ? "İzle..." : "Skor: " + score, y + 132);
		s.button(g, 35, y + 148, 70, 16, sequence.isEmpty() || over ? "Başla" : "Baştan", 0xFF2070E0, () -> {
			reset(app);
			nextRound();
		});
	}

	private void nextRound() {
		sequence.add(rng.nextInt(4));
		value = 0;
		running = true;
		at = System.currentTimeMillis() + 500L;
	}

	private void rps(GuiGraphicsExtractor g, int y) {
		String[] names = {"Taş", "Kağıt", "Makas"};
		msg(g, question, y + 30);
		msg(g, text, y + 46);
		s.center(g, "Sen " + score + " - " + value + " Telefon", W / 2, y + 66, 0xFF9FB3D1);
		for (int i = 0; i < 3; i++) {
			int idx = i;
			s.button(g, 12 + i * 40, y + 90, 36, 30, names[i], 0xFF2B3A55, () -> {
				int other = rng.nextInt(3);
				question = "Telefon: " + names[other];
				if (other == idx) {
					text = "Berabere";
				} else if ((idx + 2) % 3 == other) {
					text = "Kazandın!";
					score++;
				} else {
					text = "Kaybettin";
					value++;
				}
			});
		}
	}

	private void hang(GuiGraphicsExtractor g, String app, Spec spec, int y) {
		StringBuilder shown = new StringBuilder();
		boolean done = true;
		for (char c : word.toCharArray()) {
			int k = LETTERS.indexOf(c);
			boolean known = k >= 0 && flags[k];
			shown.append(known ? c : '_').append(' ');
			done &= known;
		}
		boolean lost = score >= 7;
		boolean solved = done;
		s.center(g, HANG[spec.a()][0] + " | Hata " + score + "/7", W / 2, y + 16, 0xFF9FB3D1);
		msg(g, lost ? word : shown.toString(), y + 34);
		msg(g, lost ? "Kaybettin!" : solved ? "Bildin!" : "", y + 48);
		for (int i = 0; i < LETTERS.length(); i++) {
			int idx = i;
			String letter = LETTERS.substring(i, i + 1);
			s.button(g, 12 + (i % 6) * 20, y + 62 + (i / 6) * 18, 18, 16, letter, flags[i] ? 0xFF181C28 : 0xFF2B3A55, () -> {
				if (flags[idx] || lost || solved) return;
				flags[idx] = true;
				if (word.indexOf(letter.charAt(0)) < 0) score++;
			});
		}
		again(g, app, y + 154);
	}

	private void xox(GuiGraphicsExtractor g, String app, Spec spec, int y) {
		int n = spec.a();
		int size = n == 3 ? 34 : 27;
		int x0 = (W - n * size) / 2;
		int winner = 0;
		for (int i = 0; i < n * n; i++) {
			if (grid[i] == 0) continue;
			int[][] dirs = {{1, 0}, {0, 1}, {1, 1}, {1, -1}};
			for (int[] d : dirs) {
				int k = 1;
				while (k < n) {
					int x = i % n + d[0] * k;
					int r = i / n + d[1] * k;
					if (x < 0 || x >= n || r < 0 || r >= n || grid[r * n + x] != grid[i]) break;
					k++;
				}
				if (k == n) winner = grid[i];
			}
		}
		int won = winner;
		for (int i = 0; i < n * n; i++) {
			int idx = i;
			s.button(g, x0 + (i % n) * size, y + 16 + (i / n) * size, size - 2, size - 2,
					grid[i] == 1 ? "X" : grid[i] == 2 ? "O" : "", 0xFF2B3A55, () -> {
						if (won == 0 && grid[idx] == 0) {
							grid[idx] = 1 + value++ % 2;
						}
					});
		}
		msg(g, won != 0 ? (won == 1 ? "X" : "O") + " kazandı!" : value == n * n ? "Berabere" : "Sıra: " + (value % 2 == 0 ? "X" : "O"),
				y + 130);
		again(g, app, y + 148);
	}
}
