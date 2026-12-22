package dev.didiclient.client.gui;

/** Every container screen, through a mixin: where its panel is. */
public interface ContainerPanel {
	int didiclient$left();

	int didiclient$top();

	int didiclient$width();

	int didiclient$height();
}
