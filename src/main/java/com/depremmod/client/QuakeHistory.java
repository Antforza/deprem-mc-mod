package com.depremmod.client;

import com.depremmod.net.DepremStartPayload;

import java.util.ArrayList;
import java.util.List;

/** Telefon uygulamasinda gosterilen son depremler (oyun acik kaldigi surece). */
public final class QuakeHistory {
	/** seconds: sallanti bitince dolar, o ana kadar -1. */
	public record Entry(DepremStartPayload data, long timeMillis, int seconds) {}

	private static final int MAX = 8;
	private static final List<Entry> ENTRIES = new ArrayList<>();

	private QuakeHistory() {}

	public static void add(DepremStartPayload payload) {
		ENTRIES.add(0, new Entry(payload, System.currentTimeMillis(), -1));
		while (ENTRIES.size() > MAX) {
			ENTRIES.remove(ENTRIES.size() - 1);
		}
	}

	public static void end(int seconds) {
		if (!ENTRIES.isEmpty() && ENTRIES.get(0).seconds() < 0) {
			Entry e = ENTRIES.get(0);
			ENTRIES.set(0, new Entry(e.data(), e.timeMillis(), seconds));
		}
	}

	public static List<Entry> all() {
		return ENTRIES;
	}
}
