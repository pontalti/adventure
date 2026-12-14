package com.adventure.application.exception;

import com.adventure.domain.book.BookId;

public final class DuplicateBookException extends RuntimeException {

	public DuplicateBookException(BookId bookId) {
		super("A book with id '" + bookId + "' already exists. Rename the file to add it as a new book.");
	}
}
