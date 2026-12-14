package com.adventure.domain.game;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.InvalidBookException;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;

/**
 * A player's run through a book. References the book by id; the book is passed in
 * when a section must be resolved.
 */
public final class GameSession {

	private final GameId id;
	private final BookId bookId;
	private int currentSectionId;
	private Health health;
	private GameStatus status;
	private final List<Integer> path;
	private Consequence lastConsequence;

	private GameSession(GameId id, BookId bookId, int currentSectionId, Health health, GameStatus status,
			List<Integer> path, Consequence lastConsequence) {
		this.id = Objects.requireNonNull(id, "id");
		this.bookId = Objects.requireNonNull(bookId, "bookId");
		this.currentSectionId = currentSectionId;
		this.health = Objects.requireNonNull(health, "health");
		this.status = Objects.requireNonNull(status, "status");
		this.path = new ArrayList<>(path);
		this.lastConsequence = lastConsequence;
	}

	/**
	 * Starts a new game at the beginning of the book, with full health.
	 *
	 * @throws InvalidBookException when the book breaks any structural rule
	 */
	public static GameSession start(GameId id, Book book) {
		var violations = book.validate();
		if (!violations.isEmpty()) {
			throw new InvalidBookException(book.id(), violations);
		}
		Section beginning = book.beginning().orElseThrow();
		return new GameSession(id, book.id(), beginning.id(), Health.initial(), GameStatus.IN_PROGRESS,
				List.of(beginning.id()), null);
	}

	/**
	 * Rebuilds a session from stored state (saved progression).
	 */
	public static GameSession restore(GameId id, BookId bookId, int currentSectionId, Health health,
			GameStatus status, List<Integer> path, Consequence lastConsequence) {
		return new GameSession(id, bookId, currentSectionId, health, status, path, lastConsequence);
	}

	/**
	 * Picks an option of the current section: applies its consequence, then moves to the
	 * next section unless the player died.
	 *
	 * @param optionIndex zero-based index of the option
	 */
	public void choose(Book book, int optionIndex) {
		ensureSameBook(book);
		if (status.isOver()) {
			throw new GameOverException(id, status);
		}

		Section current = currentSection(book);
		Option option = current.option(optionIndex)
				.orElseThrow(() -> new InvalidChoiceException(current.id(), optionIndex));

		lastConsequence = option.consequence();
		option.findConsequence().ifPresent(this::apply);
		if (health.isDepleted()) {
			status = GameStatus.DEAD;
			return;
		}

		currentSectionId = option.gotoId();
		path.add(currentSectionId);
		if (currentSection(book).isEnding()) {
			status = GameStatus.COMPLETED;
		}
	}

	public Section currentSection(Book book) {
		ensureSameBook(book);
		return book.section(currentSectionId).orElseThrow(() -> new IllegalStateException(
				"Section " + currentSectionId + " not found in book " + bookId));
	}

	private void apply(Consequence consequence) {
		health = switch (consequence.type()) {
			case LOSE_HEALTH -> health.lose(consequence.value());
			case GAIN_HEALTH -> health.gain(consequence.value());
		};
	}

	private void ensureSameBook(Book book) {
		if (!bookId.equals(book.id())) {
			throw new IllegalArgumentException("Game " + id + " belongs to book " + bookId + ", not " + book.id());
		}
	}

	public GameId id() {
		return id;
	}

	public BookId bookId() {
		return bookId;
	}

	public int currentSectionId() {
		return currentSectionId;
	}

	public Health health() {
		return health;
	}

	public GameStatus status() {
		return status;
	}

	/** Ids of the visited sections, in order, starting with the beginning. */
	public List<Integer> path() {
		return List.copyOf(path);
	}

	/** Consequence of the last choice, if it had one. */
	public Optional<Consequence> lastConsequence() {
		return Optional.ofNullable(lastConsequence);
	}
}
