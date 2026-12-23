package dev.didiclient.client.skyblock;

/** Counts something per hour. Like the session's, the clock stops while nothing comes in. */
public final class Rate {
	private static final int IDLE_MILLIS = 120_000;
	private static final int MIN_MILLIS = 10_000;
	private double total;
	private long active;
	private long last;

	public void add(double amount) {
		long now = SkyBlock.now();
		if (this.last != 0) this.active += Math.clamp(now - this.last, 0, IDLE_MILLIS);
		this.last = now;
		this.total += amount;
	}

	public double total() {
		return this.total;
	}

	public long active() {
		return this.last == 0 ? 0 : this.active + Math.clamp(SkyBlock.now() - this.last, 0, IDLE_MILLIS);
	}

	/** NaN when it is too early to say. */
	public double perHour(double amount) {
		long active = this.active();
		return active < MIN_MILLIS ? Double.NaN : amount * 3_600_000 / active;
	}

	public double perHour() {
		return this.perHour(this.total);
	}

	public void reset() {
		this.total = 0;
		this.active = 0;
		this.last = 0;
	}
}
