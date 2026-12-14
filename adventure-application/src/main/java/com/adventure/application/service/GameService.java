package com.adventure.application.service;

import java.util.Objects;

import com.adventure.application.exception.BookNotFoundException;
import com.adventure.application.exception.GameNotFoundException;
import com.adventure.application.port.in.GameView;
import com.adventure.application.port.in.GetGameUseCase;
import com.adventure.application.port.in.MakeChoiceUseCase;
import com.adventure.application.port.in.StartGameUseCase;
import com.adventure.application.port.out.BookRepository;
import com.adventure.application.port.out.GameRepository;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;

public final class GameService implements StartGameUseCase, MakeChoiceUseCase, GetGameUseCase {

	private final BookRepository books;
	private final GameRepository games;

	public GameService(BookRepository books, GameRepository games) {
		this.books = Objects.requireNonNull(books, "books");
		this.games = Objects.requireNonNull(games, "games");
	}

	@Override
	public GameView startGame(BookId bookId) {
		Book book = loadBook(bookId);
		GameSession game = GameSession.start(GameId.newId(), book);
		games.save(game);
		return GameView.of(game, book);
	}

	@Override
	public GameView choose(GameId gameId, int optionIndex) {
		GameSession game = loadGame(gameId);
		Book book = loadBook(game.bookId());
		game.choose(book, optionIndex);
		games.save(game);
		return GameView.of(game, book);
	}

	@Override
	public GameView getGame(GameId gameId) {
		GameSession game = loadGame(gameId);
		return GameView.of(game, loadBook(game.bookId()));
	}

	private Book loadBook(BookId bookId) {
		return books.findById(bookId).orElseThrow(() -> new BookNotFoundException(bookId));
	}

	private GameSession loadGame(GameId gameId) {
		return games.findById(gameId).orElseThrow(() -> new GameNotFoundException(gameId));
	}
}
