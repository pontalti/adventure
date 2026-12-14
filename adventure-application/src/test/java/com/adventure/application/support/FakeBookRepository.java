package com.adventure.application.support;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import com.adventure.application.port.out.BookRepository;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

public final class FakeBookRepository implements BookRepository {

	private final Map<BookId, Book> books = new LinkedHashMap<>();

	public FakeBookRepository(Book... books) {
		for (Book book : books) {
			this.books.put(book.id(), book);
		}
	}

	@Override
	public List<Book> findAll() {
		return List.copyOf(books.values());
	}

	@Override
	public Optional<Book> findById(BookId bookId) {
		return Optional.ofNullable(books.get(bookId));
	}

	@Override
	public void save(Book book) {
		books.put(book.id(), book);
	}
}
