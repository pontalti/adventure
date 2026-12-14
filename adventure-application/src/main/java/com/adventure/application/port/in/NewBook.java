package com.adventure.application.port.in;

import java.util.Objects;

import com.adventure.domain.book.BookMetadata;

/**
 * A book file to add to the library.
 *
 * @param fileName the book id is derived from it, as for the provided books
 * @param content  the file, in the same format as the provided books
 * @param metadata optional description, category and tags; they take precedence over
 *                 the ones the file may carry
 */
public record NewBook(String fileName, byte[] content, BookMetadata metadata) {

	public NewBook {
		Objects.requireNonNull(fileName, "fileName");
		Objects.requireNonNull(content, "content");
		metadata = metadata == null ? BookMetadata.EMPTY : metadata;
	}
}
