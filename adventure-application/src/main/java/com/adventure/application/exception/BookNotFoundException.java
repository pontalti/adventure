package com.adventure.application.exception;

import com.adventure.domain.book.BookId;

public final class BookNotFoundException extends NotFoundException {

	public BookNotFoundException(BookId bookId) {
		super("Book '" + bookId + "' not found");
	}
}
