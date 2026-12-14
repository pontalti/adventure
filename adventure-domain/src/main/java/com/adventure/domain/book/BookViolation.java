package com.adventure.domain.book;

import java.util.Objects;

/**
 * A structural rule broken by a book.
 */
public record BookViolation(Rule rule, String message) {

	public enum Rule {
		NO_BEGINNING,
		MULTIPLE_BEGINNINGS,
		NO_ENDING,
		INVALID_NEXT_SECTION,
		NON_ENDING_SECTION_WITHOUT_OPTIONS,
		DUPLICATE_SECTION_ID
	}

	public BookViolation {
		Objects.requireNonNull(rule, "rule");
		Objects.requireNonNull(message, "message");
	}
}
