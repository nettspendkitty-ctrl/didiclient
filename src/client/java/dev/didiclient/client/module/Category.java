package dev.didiclient.client.module;

public enum Category {
	/** No modules, but a page of its own. */
	DASHBOARD("Dashboard"),
	SKYBLOCK("SkyBlock"),
	BUDDY("Buddy"),
	GAME("In game"),
	LOOKS("Looks"),
	THEME("Theme");

	public final String title;

	Category(String title) {
		this.title = title;
	}
}
