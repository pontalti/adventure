package com.adventure.domain.book;

import java.util.Objects;

/**
 * Effect triggered when the player picks an option.
 *
 * @param type  what the consequence does
 * @param value amount of health points affected (never negative)
 * @param text  narrative shown to the player
 */
public record Consequence(ConsequenceType type, int value, String text) {

	public Consequence {
		Objects.requireNonNull(type, "type");
		if (value < 0) {
			throw new IllegalArgumentException("Consequence value must not be negative: " + value);
		}
		text = text == null ? "" : text;
	}
}
