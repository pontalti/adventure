package com.adventure.application.port.in;

import java.util.List;
import java.util.Optional;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.Section;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;
import com.adventure.domain.game.GameStatus;

/**
 * Snapshot of a game, with everything the game screen needs.
 *
 * @param lastConsequence consequence of the last choice, {@code null} when it had none
 */
public record GameView(GameId gameId, BookId bookId, String bookTitle, Section currentSection, int health,
		GameStatus status, Consequence lastConsequence, List<Integer> path) {

	public GameView {
		path = List.copyOf(path);
	}

	public static GameView of(GameSession game, Book book) {
		return new GameView(game.id(), book.id(), book.title(), game.currentSection(book), game.health().points(),
				game.status(), game.lastConsequence().orElse(null), game.path());
	}

	public Optional<Consequence> findLastConsequence() {
		return Optional.ofNullable(lastConsequence);
	}
}
