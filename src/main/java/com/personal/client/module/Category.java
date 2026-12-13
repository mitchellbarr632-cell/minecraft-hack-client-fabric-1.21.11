package com.personal.client.module;

public enum Category {
	RENDER("Render"),
	WORLD("World"),
	UTILITY("Utility");

	public final String label;

	Category(String label) {
		this.label = label;
	}
}
