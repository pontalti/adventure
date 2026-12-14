package com.adventure.application.port.out;

import java.util.List;
import java.util.Optional;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

public interface BookRepository {

	List<Book> findAll();

	Optional<Book> findById(BookId bookId);

	/** Adds a book; it must still be there after a restart. */
	void save(Book book);
}
