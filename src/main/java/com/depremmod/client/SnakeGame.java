package com.depremmod.client;

import java.util.ArrayDeque;
import java.util.Random;

/** Klasik yilan oyunu. */
public final class SnakeGame {
	public final int w;
	public final int h;
	public final ArrayDeque<int[]> body = new ArrayDeque<>();
	public int[] food;
	public boolean dead;
	/** Adim suresi (ms) ve duvarlar olduruyor mu. */
	public long speed = 190L;
	public boolean walls;
	private int dx = 1;
	private int dy = 0;
	private int ndx = 1;
	private int ndy = 0;
	private long last;
	private final Random rng = new Random();

	public SnakeGame(int w, int h) {
		this.w = w;
		this.h = h;
		body.add(new int[] {3, h / 2});
		body.add(new int[] {2, h / 2});
		placeFood();
	}

	public int score() {
		return body.size() - 2;
	}

	public void turn(int x, int y) {
		if (x != -dx || y != -dy) {
			ndx = x;
			ndy = y;
		}
	}

	public void update() {
		long now = System.currentTimeMillis();
		if (dead || now - last < speed) {
			return;
		}
		last = now;
		dx = ndx;
		dy = ndy;
		int[] head = body.peekFirst();
		if (walls && (head[0] + dx < 0 || head[0] + dx >= w || head[1] + dy < 0 || head[1] + dy >= h)) {
			dead = true;
			return;
		}
		int[] next = {(head[0] + dx + w) % w, (head[1] + dy + h) % h};
		boolean eat = next[0] == food[0] && next[1] == food[1];
		if (!eat) {
			body.pollLast();
		}
		if (occupied(next[0], next[1])) {
			dead = true;
			return;
		}
		body.addFirst(next);
		if (eat) {
			placeFood();
		}
	}

	private boolean occupied(int x, int y) {
		for (int[] p : body) {
			if (p[0] == x && p[1] == y) {
				return true;
			}
		}
		return false;
	}

	private void placeFood() {
		int x;
		int y;
		do {
			x = rng.nextInt(w);
			y = rng.nextInt(h);
		} while (occupied(x, y));
		food = new int[] {x, y};
	}
}
