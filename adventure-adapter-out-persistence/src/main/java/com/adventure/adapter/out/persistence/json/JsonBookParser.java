package com.adventure.adapter.out.persistence.json;

import java.nio.charset.StandardCharsets;
import java.util.Objects;

import org.springframework.stereotype.Component;

import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.application.port.out.BookParser;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Reads uploaded books with the same rules as the provided ones (ids as numbers or
 * strings, unknown fields ignored, enums in any case). Only a file that is not a book
 * is refused: structural problems are left to the domain validation.
 */
@Component
public class JsonBookParser implements BookParser {

	private final ObjectMapper mapper;

	public JsonBookParser(ObjectMapper mapper) {
		this.mapper = Objects.requireNonNull(mapper, "mapper");
	}

	@Override
	public Book parse(BookId bookId, byte[] content) {
		if (new String(content, StandardCharsets.UTF_8).isBlank()) {
			throw new InvalidBookFileException("The file is empty");
		}
		BookDocument document;
		try {
			document = mapper.readValue(content, BookDocument.class);
		} catch (JacksonException e) {
			throw new InvalidBookFileException("The file is not valid JSON: " + e.getOriginalMessage(), e);
		}
		if (document == null) {
			throw new InvalidBookFileException("The file is empty");
		}
		try {
			return BookDocumentMapper.toDomain(bookId, document);
		} catch (IllegalArgumentException | NullPointerException e) {
			throw new InvalidBookFileException("The file is not a book: " + e.getMessage(), e);
		}
	}
}
