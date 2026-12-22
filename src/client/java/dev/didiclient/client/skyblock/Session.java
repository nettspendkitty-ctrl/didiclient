package dev.didiclient.client.skyblock;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** What you earned since the last reset. The clock stops while nothing comes in, so a break does not spoil the rates. */
public final class Session {
	/** Active time covered by one bar of the graph. */
	public static final int BAR_MILLIS = 30_000;
	private static final int IDLE_MILLIS = 120_000;
	/** Rates jump around too much before this. */
	private static final int MIN_MILLIS = 10_000;

	/** Coins and experience earned in one bar. */
	private final List<double[]> bars = new ArrayList<>();
	private final Map<String, Double> skills = new HashMap<>();
	private double coins;
	private double xp;
	private long active;
	private long lastTick;
	private long lastGain;
	private boolean started;

	void tick(long now, boolean onSkyBlock) {
		// Capped, for when the computer was asleep.
		if (onSkyBlock && this.running(now)) this.active += Math.clamp(now - this.lastTick, 0, 30_000);
		this.lastTick = now;
	}

	private boolean running(long now) {
		return this.started && now - this.lastGain < IDLE_MILLIS;
	}

	boolean idle(long now) {
		return this.started && !this.running(now);
	}

	private void gain(int kind, double amount, long now) {
		if (!this.running(now)) this.lastTick = now;
		this.started = true;
		this.lastGain = now;
		int bar = (int) (this.active / BAR_MILLIS);
		while (this.bars.size() <= bar) this.bars.add(new double[2]);
		this.bars.get(bar)[kind] += amount;
	}

	void addCoins(double amount, long now) {
		this.coins += amount;
		this.gain(0, amount, now);
	}

	/** Takes coins back that turned out not to be earned. */
	void removeCoins(double amount) {
		this.coins = Math.max(0, this.coins - amount);
		double[] last = this.bars.getLast();
		last[0] = Math.max(0, last[0] - amount);
	}

	void addXp(String skill, double amount, long now) {
		this.xp += amount;
		this.skills.merge(skill, amount, Double::sum);
		this.gain(1, amount, now);
	}

	public double coins() {
		return this.coins;
	}

	public double xp() {
		return this.xp;
	}

	public long active() {
		return this.active;
	}

	/** Per hour, or NaN when it is too early to say. */
	private double perHour(double amount) {
		return this.active < MIN_MILLIS ? Double.NaN : amount * 3_600_000 / this.active;
	}

	public double coinsPerHour() {
		return this.perHour(this.coins);
	}

	public double xpPerHour() {
		return this.perHour(this.xp);
	}

	public double xpPerHour(String skill) {
		return this.perHour(this.skills.getOrDefault(skill, 0.0));
	}

	/** The rates of the last bars, oldest first. */
	public double[] graph(boolean xp, int count) {
		int size = this.started ? (int) (this.active / BAR_MILLIS) + 1 : 0;
		double[] rates = new double[Math.min(size, count)];

		for (int i = 0; i < rates.length; i++) {
			int bar = size - rates.length + i;
			double amount = bar < this.bars.size() ? this.bars.get(bar)[xp ? 1 : 0] : 0;
			// The last bar is still filling up.
			long millis = bar == size - 1 ? Math.max(MIN_MILLIS, this.active % BAR_MILLIS) : BAR_MILLIS;
			rates[i] = amount * 3_600_000 / millis;
		}

		return rates;
	}
}
