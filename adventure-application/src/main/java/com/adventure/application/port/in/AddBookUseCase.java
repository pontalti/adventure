package com.adventure.application.port.in;

import com.adventure.application.exception.DuplicateBookException;
import com.adventure.application.exception.InvalidBookFileException;

public interface AddBookUseCase {

	/**
	 * Adds a book to the library. A book breaking the structural rules is added too and
	 * reported as not playable, like the provided ones.
	 *
	 * @throws InvalidBookFileException when the file is not a book
	 * @throws DuplicateBookException   when a book with the same id already exists
	 */
	BookOverview addBook(NewBook newBook);
}
