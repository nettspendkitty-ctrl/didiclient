package dev.didiclient.client.module;

public enum Category {
	BUDDY("Buddy"),
	GAME("In game"),
	THEME("Theme");

	public final String title;

	Category(String title) {
		this.title = title;
	}
}
