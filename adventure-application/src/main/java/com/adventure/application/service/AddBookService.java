package com.adventure.application.service;

import java.util.Objects;

import com.adventure.application.exception.DuplicateBookException;
import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.application.port.in.AddBookUseCase;
import com.adventure.application.port.in.BookOverview;
import com.adventure.application.port.in.NewBook;
import com.adventure.application.port.out.BookParser;
import com.adventure.application.port.out.BookRepository;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

public final class AddBookService implements AddBookUseCase {

	private final BookRepository books;
	private final BookParser parser;

	public AddBookService(BookRepository books, BookParser parser) {
		this.books = Objects.requireNonNull(books, "books");
		this.parser = Objects.requireNonNull(parser, "parser");
	}

	/** Synchronized: checking the id and saving must not interleave between two uploads. */
	@Override
	public synchronized BookOverview addBook(NewBook newBook) {
		BookId id = idOf(newBook.fileName());
		if (books.findById(id).isPresent()) {
			throw new DuplicateBookException(id);
		}
		Book parsed = parser.parse(id, newBook.content());
		Book book = parsed.withMetadata(newBook.metadata().orElse(parsed.metadata()));
		books.save(book);
		return BookOverview.from(book);
	}

	private static BookId idOf(String fileName) {
		try {
			return BookId.fromFileName(fileName);
		} catch (IllegalArgumentException e) {
			throw new InvalidBookFileException(e.getMessage(), e);
		}
	}
}
