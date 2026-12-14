package com.adventure.application.port.out;

import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

/**
 * Reads a book from its file format. Implemented by the persistence adapter, which owns
 * the JSON format: the application never deals with JSON itself.
 */
public interface BookParser {

	/**
	 * @throws InvalidBookFileException when the content is not a book (empty, malformed,
	 *                                  missing required fields); a book breaking the
	 *                                  structural rules is returned as is
	 */
	Book parse(BookId bookId, byte[] content);
}
