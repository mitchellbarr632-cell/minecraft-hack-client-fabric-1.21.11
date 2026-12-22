package com.personal.client.module;

/** Each category becomes one panel in the menu. Order here is the left-to-right order. */
public enum Category {
	COMBAT("Combat"),
	MISC("Misc"),
	RENDER("Render"),
	VISUALS("Visuals"),
	CLIENT("Client");

	public final String label;

	Category(String label) {
		this.label = label;
	}
}
