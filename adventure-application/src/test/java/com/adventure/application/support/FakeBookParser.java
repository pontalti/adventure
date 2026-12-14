package com.adventure.application.support;

import java.nio.charset.StandardCharsets;
import java.util.function.Function;

import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.application.port.out.BookParser;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

/**
 * Returns a fixed book for any content, except {@code "not a book"} which is refused.
 */
public final class FakeBookParser implements BookParser {

	private final Function<BookId, Book> books;
	private int calls;

	public FakeBookParser(Function<BookId, Book> books) {
		this.books = books;
	}

	@Override
	public Book parse(BookId bookId, byte[] content) {
		calls++;
		if (new String(content, StandardCharsets.UTF_8).equals("not a book")) {
			throw new InvalidBookFileException("Invalid JSON");
		}
		return books.apply(bookId);
	}

	public int calls() {
		return calls;
	}
}
