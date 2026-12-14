package com.adventure.application.service;

import static java.util.Comparator.comparing;

import java.util.List;
import java.util.Objects;

import com.adventure.application.exception.BookNotFoundException;
import com.adventure.application.port.in.BookOverview;
import com.adventure.application.port.in.BookQuery;
import com.adventure.application.port.in.GetBookUseCase;
import com.adventure.application.port.in.ListBooksUseCase;
import com.adventure.application.port.out.BookRepository;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

public final class BookCatalogService implements ListBooksUseCase, GetBookUseCase {

	private final BookRepository books;

	public BookCatalogService(BookRepository books) {
		this.books = Objects.requireNonNull(books, "books");
	}

	@Override
	public List<BookOverview> listBooks(BookQuery query) {
		return books.findAll().stream()
				.filter(query::matches)
				.sorted(comparing(Book::title, String.CASE_INSENSITIVE_ORDER))
				.map(BookOverview::from)
				.toList();
	}

	@Override
	public BookOverview getBook(BookId bookId) {
		return books.findById(bookId)
				.map(BookOverview::from)
				.orElseThrow(() -> new BookNotFoundException(bookId));
	}
}
