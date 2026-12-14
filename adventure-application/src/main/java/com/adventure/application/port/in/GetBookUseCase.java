package com.adventure.application.port.in;

import com.adventure.application.exception.BookNotFoundException;
import com.adventure.domain.book.BookId;

public interface GetBookUseCase {

	/**
	 * @throws BookNotFoundException when no book has this id
	 */
	BookOverview getBook(BookId bookId);
}
