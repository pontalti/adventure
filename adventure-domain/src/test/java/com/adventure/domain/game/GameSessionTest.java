package com.adventure.domain.game;

import static com.adventure.domain.TestBooks.begin;
import static com.adventure.domain.TestBooks.book;
import static com.adventure.domain.TestBooks.end;
import static com.adventure.domain.TestBooks.go;
import static com.adventure.domain.TestBooks.lose;
import static com.adventure.domain.TestBooks.node;
import static com.adventure.domain.TestBooks.validBook;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.InvalidBookException;

class GameSessionTest {

	private final Book book = validBook();

	@Test
	void starts_at_the_beginning_with_full_health() {
		var game = GameSession.start(GameId.newId(), book);

		assertThat(game.currentSectionId()).isEqualTo(1);
		assertThat(game.health().points()).isEqualTo(Health.INITIAL_POINTS);
		assertThat(game.status()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(game.path()).containsExactly(1);
		assertThat(game.lastConsequence()).isEmpty();
	}

	@Test
	void refuses_to_start_an_invalid_book() {
		var invalid = book(begin(1, go(999)), end(2));

		assertThatExceptionOfType(InvalidBookException.class)
				.isThrownBy(() -> GameSession.start(GameId.newId(), invalid))
				.satisfies(e -> assertThat(e.violations()).isNotEmpty());
	}

	@Test
	void moves_to_the_section_of_the_chosen_option() {
		var game = GameSession.start(GameId.newId(), book);

		game.choose(book, 0);

		assertThat(game.currentSectionId()).isEqualTo(20);
		assertThat(game.path()).containsExactly(1, 20);
		assertThat(game.status()).isEqualTo(GameStatus.IN_PROGRESS);
	}

	@Test
	void applies_health_loss() {
		var game = GameSession.start(GameId.newId(), book);

		game.choose(book, 0);

		assertThat(game.health().points()).isEqualTo(6);
		assertThat(game.lastConsequence()).hasValueSatisfying(
				consequence -> assertThat(consequence.type()).isEqualTo(ConsequenceType.LOSE_HEALTH));
	}

	@Test
	void applies_health_gain() {
		var game = GameSession.start(GameId.newId(), book);

		game.choose(book, 0); // -4 → 6
		game.choose(book, 1); // +3 → 9

		assertThat(game.health().points()).isEqualTo(9);
		assertThat(game.currentSectionId()).isEqualTo(300);
	}

	@Test
	void clears_last_consequence_when_the_choice_has_none() {
		var game = GameSession.start(GameId.newId(), book);

		game.choose(book, 0); // with consequence
		game.choose(book, 0); // without

		assertThat(game.lastConsequence()).isEmpty();
	}

	@Test
	void completes_when_an_ending_is_reached() {
		var game = GameSession.start(GameId.newId(), book);

		game.choose(book, 1);

		assertThat(game.currentSectionId()).isEqualTo(200);
		assertThat(game.status()).isEqualTo(GameStatus.COMPLETED);
	}

	@Test
	void dies_when_health_reaches_zero_and_stays_on_the_current_section() {
		var deadly = book(begin(1, lose(2, 10)), end(2));
		var game = GameSession.start(GameId.newId(), deadly);

		game.choose(deadly, 0);

		assertThat(game.health().points()).isZero();
		assertThat(game.status()).isEqualTo(GameStatus.DEAD);
		assertThat(game.currentSectionId()).isEqualTo(1);
	}

	@Test
	void dies_after_several_wounds() {
		var deadly = book(begin(1, lose(2, 6)), node(2, lose(3, 6)), end(3));
		var game = GameSession.start(GameId.newId(), deadly);

		game.choose(deadly, 0);
		game.choose(deadly, 0);

		assertThat(game.status()).isEqualTo(GameStatus.DEAD);
	}

	@Test
	void rejects_an_option_that_does_not_exist() {
		var game = GameSession.start(GameId.newId(), book);

		assertThatExceptionOfType(InvalidChoiceException.class).isThrownBy(() -> game.choose(book, 5));
		assertThatExceptionOfType(InvalidChoiceException.class).isThrownBy(() -> game.choose(book, -1));
	}

	@Test
	void rejects_choices_once_the_game_is_over() {
		var game = GameSession.start(GameId.newId(), book);
		game.choose(book, 1);

		assertThatExceptionOfType(GameOverException.class).isThrownBy(() -> game.choose(book, 0));
	}

	@Test
	void rejects_a_different_book() {
		var game = GameSession.start(GameId.newId(), book);
		var other = new Book(new BookId("other"), "Other", "Someone", Difficulty.HARD, book.sections());

		assertThatIllegalArgumentException().isThrownBy(() -> game.choose(other, 0));
	}

	@Test
	void restores_a_saved_game() {
		var id = GameId.newId();

		var game = GameSession.restore(id, book.id(), 20, new Health(6), GameStatus.IN_PROGRESS, List.of(1, 20), null);
		game.choose(book, 0);

		assertThat(game.id()).isEqualTo(id);
		assertThat(game.currentSectionId()).isEqualTo(30);
		assertThat(game.path()).containsExactly(1, 20, 30);
	}
}
