package com.adventure.domain.book;

import java.util.List;

import com.adventure.domain.DomainException;

public final class InvalidBookException extends DomainException {

	private final BookId bookId;
	private final List<BookViolation> violations;

	public InvalidBookException(BookId bookId, List<BookViolation> violations) {
		super("Book '" + bookId + "' is invalid: "
				+ violations.stream().map(BookViolation::message).toList());
		this.bookId = bookId;
		this.violations = List.copyOf(violations);
	}

	public BookId bookId() {
		return bookId;
	}

	public List<BookViolation> violations() {
		return violations;
	}
}
