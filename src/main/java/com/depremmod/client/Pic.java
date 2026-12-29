package com.depremmod.client;

import net.minecraft.client.gui.GuiGraphicsExtractor;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;

/** Kucuk piksel resmi (Paint, fotograf). Doku yuklemeden fill ile cizilir. */
public final class Pic {
	public final int w;
	public final int h;
	public final int[] px;

	public Pic(int w, int h) {
		this.w = w;
		this.h = h;
		this.px = new int[w * h];
		java.util.Arrays.fill(px, 0xFFFFFFFF);
	}

	public void draw(GuiGraphicsExtractor g, int x, int y, int width, int height) {
		for (int row = 0; row < h; row++) {
			int y0 = y + row * height / h;
			int y1 = y + (row + 1) * height / h;
			int start = 0;
			for (int col = 1; col <= w; col++) {
				if (col == w || px[row * w + col] != px[row * w + start]) {
					g.fill(x + start * width / w, y0, x + col * width / w, y1, px[row * w + start]);
					start = col;
				}
			}
		}
	}

	public Pic copy() {
		Pic p = new Pic(w, h);
		System.arraycopy(px, 0, p.px, 0, px.length);
		return p;
	}

	public String encode() {
		StringBuilder sb = new StringBuilder();
		for (int v : px) {
			sb.append(Integer.toHexString(v)).append(',');
		}
		return sb.toString();
	}

	public void decode(String s) {
		if (s == null || s.isEmpty()) {
			return;
		}
		String[] parts = s.split(",");
		for (int i = 0; i < parts.length && i < px.length; i++) {
			try {
				px[i] = Integer.parseUnsignedInt(parts[i], 16);
			} catch (NumberFormatException e) {
				return;
			}
		}
	}

	/** Dosyadaki resmi ortadan kirpip w x h boyutuna indirir. Okunamazsa null. */
	public static Pic load(Path file, int w, int h) {
		try {
			BufferedImage img = ImageIO.read(file.toFile());
			if (img == null) {
				return null;
			}
			double scale = Math.min(img.getWidth() / (double) w, img.getHeight() / (double) h);
			double offX = (img.getWidth() - w * scale) / 2.0;
			double offY = (img.getHeight() - h * scale) / 2.0;
			Pic p = new Pic(w, h);
			for (int y = 0; y < h; y++) {
				for (int x = 0; x < w; x++) {
					int sx = Math.min(img.getWidth() - 1, (int) (offX + (x + 0.5) * scale));
					int sy = Math.min(img.getHeight() - 1, (int) (offY + (y + 0.5) * scale));
					// Renkleri biraz sadelestir: cizim hizlanir
					p.px[y * w + x] = 0xFF000000 | (img.getRGB(sx, sy) & 0x00F0F0F0);
				}
			}
			return p;
		} catch (IOException | RuntimeException | LinkageError e) {
			return null;
		}
	}
}
