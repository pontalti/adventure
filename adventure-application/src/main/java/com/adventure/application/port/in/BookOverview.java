package com.adventure.application.port.in;

import java.util.List;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookViolation;
import com.adventure.domain.book.Difficulty;

/**
 * What the library shows about a book, including whether it can be played.
 *
 * @param category         {@code null} when unknown
 * @param estimatedMinutes time to read the whole book, see {@code ReadingTime}
 */
public record BookOverview(BookId id, String title, String author, Difficulty difficulty, int sectionCount,
		List<BookViolation> violations, String description, String category, List<String> tags,
		int estimatedMinutes) {

	public BookOverview {
		violations = List.copyOf(violations);
		tags = List.copyOf(tags);
	}

	public static BookOverview from(Book book) {
		var metadata = book.metadata();
		return new BookOverview(book.id(), book.title(), book.author(), book.difficulty(), book.sections().size(),
				book.validate(), metadata.description(), metadata.category(), metadata.tags(),
				book.estimatedMinutes());
	}

	public boolean playable() {
		return violations.isEmpty();
	}
}
