package com.adventure.application.port.in;

import java.util.Locale;
import java.util.stream.Stream;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.Difficulty;

/**
 * Search criteria for the library.
 *
 * @param search     free text matched against title, author, category and tags (case-insensitive);
 *                   blank = any
 * @param difficulty difficulty filter; {@code null} = any
 * @param category   category filter (case-insensitive); {@code null} or blank = any
 */
public record BookQuery(String search, Difficulty difficulty, String category) {

	public BookQuery {
		search = search == null ? "" : search.strip();
		category = category == null || category.isBlank() ? null : category.strip();
	}

	public BookQuery(String search, Difficulty difficulty) {
		this(search, difficulty, null);
	}

	public static BookQuery all() {
		return new BookQuery("", null, null);
	}

	public boolean matches(Book book) {
		return matchesText(book)
				&& (difficulty == null || difficulty == book.difficulty())
				&& (category == null || book.metadata().findCategory().filter(category::equalsIgnoreCase).isPresent());
	}

	private boolean matchesText(Book book) {
		if (search.isEmpty()) {
			return true;
		}
		String needle = search.toLowerCase(Locale.ROOT);
		var metadata = book.metadata();
		return Stream.concat(
				Stream.of(book.title(), book.author(), metadata.findCategory().orElse("")),
				metadata.tags().stream())
				.anyMatch(text -> text.toLowerCase(Locale.ROOT).contains(needle));
	}
}
