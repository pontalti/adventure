package com.adventure.application.port.in;

import com.adventure.application.exception.BookNotFoundException;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.InvalidBookException;

public interface StartGameUseCase {

	/**
	 * @throws BookNotFoundException when no book has this id
	 * @throws InvalidBookException  when the book breaks a structural rule
	 */
	GameView startGame(BookId bookId);
}
