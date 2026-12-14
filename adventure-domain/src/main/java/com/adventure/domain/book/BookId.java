package com.adventure.domain.book;

import java.util.Locale;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Identifier of a book (e.g. a slug such as {@code "the-prisoner"}).
 */
public record BookId(String value) {

	private static final Pattern NOT_SLUG = Pattern.compile("[^a-z0-9]+");

	public BookId {
		Objects.requireNonNull(value, "value");
		if (value.isBlank()) {
			throw new IllegalArgumentException("BookId must not be blank");
		}
	}

	/**
	 * Derives the id from a book file name: {@code "The Prisoner (v2).JSON"} → {@code "the-prisoner-v2"}.
	 * Only letters, digits and dashes remain, so the id is also a safe file name.
	 *
	 * @throws IllegalArgumentException when nothing usable is left
	 */
	public static BookId fromFileName(String fileName) {
		String name = Objects.requireNonNull(fileName, "fileName").strip().toLowerCase(Locale.ROOT);
		int slash = Math.max(name.lastIndexOf('/'), name.lastIndexOf('\\'));
		name = name.substring(slash + 1);
		if (name.endsWith(".json")) {
			name = name.substring(0, name.length() - ".json".length());
		}
		String slug = NOT_SLUG.matcher(name).replaceAll("-").replaceAll("(^-+)|(-+$)", "");
		if (slug.isEmpty()) {
			throw new IllegalArgumentException("Cannot derive a book id from file name '" + fileName + "'");
		}
		return new BookId(slug);
	}

	@Override
	public String toString() {
		return value;
	}
}
