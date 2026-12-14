package com.personal.client.module;

/** Each category becomes one column in the menu. Order here is the left-to-right order. */
public enum Category {
	ESP("ESP"),
	VISUAL("Visual"),
	WORLD("World"),
	UTILITY("Utility");

	public final String label;

	Category(String label) {
		this.label = label;
	}
}
