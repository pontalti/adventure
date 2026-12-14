package com.adventure.application.service;

import static com.adventure.application.support.Books.crystalCaverns;
import static com.adventure.application.support.Books.piratesOfTheJadeSea;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;

import com.adventure.application.exception.BookNotFoundException;
import com.adventure.application.exception.GameNotFoundException;
import com.adventure.application.support.FakeBookRepository;
import com.adventure.application.support.FakeGameRepository;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.InvalidBookException;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameStatus;

class GameServiceTest {

	private static final BookId CRYSTAL = new BookId("crystal-caverns");

	private final FakeGameRepository games = new FakeGameRepository();
	private final GameService service = new GameService(
			new FakeBookRepository(crystalCaverns(), piratesOfTheJadeSea()), games);

	@Test
	void starts_a_game_at_the_beginning_and_saves_it() {
		var view = service.startGame(CRYSTAL);

		assertThat(view.bookTitle()).isEqualTo("The Crystal Caverns");
		assertThat(view.currentSection().id()).isEqualTo(1);
		assertThat(view.health()).isEqualTo(10);
		assertThat(view.status()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(games.findById(view.gameId())).isPresent();
	}

	@Test
	void refuses_to_start_an_unknown_book() {
		assertThatExceptionOfType(BookNotFoundException.class)
				.isThrownBy(() -> service.startGame(new BookId("unknown")));
	}

	@Test
	void refuses_to_start_an_invalid_book() {
		assertThatExceptionOfType(InvalidBookException.class)
				.isThrownBy(() -> service.startGame(new BookId("pirates-jade-sea")));
	}

	@Test
	void applies_a_choice_and_saves_the_progress() {
		var started = service.startGame(CRYSTAL);

		var view = service.choose(started.gameId(), 0);

		assertThat(view.currentSection().id()).isEqualTo(20);
		assertThat(view.health()).isEqualTo(6);
		assertThat(view.findLastConsequence()).hasValueSatisfying(
				consequence -> assertThat(consequence.type()).isEqualTo(ConsequenceType.LOSE_HEALTH));
		assertThat(view.path()).containsExactly(1, 20);
		assertThat(games.saveCount()).isEqualTo(2);
	}

	@Test
	void reports_the_end_of_the_game() {
		var started = service.startGame(CRYSTAL);

		var view = service.choose(started.gameId(), 1);

		assertThat(view.status()).isEqualTo(GameStatus.COMPLETED);
		assertThat(view.currentSection().isEnding()).isTrue();
	}

	@Test
	void returns_the_current_state_of_a_game() {
		var started = service.startGame(CRYSTAL);
		service.choose(started.gameId(), 0);

		var view = service.getGame(started.gameId());

		assertThat(view.currentSection().id()).isEqualTo(20);
		assertThat(view.health()).isEqualTo(6);
	}

	@Test
	void fails_when_game_does_not_exist() {
		var unknown = GameId.newId();

		assertThatExceptionOfType(GameNotFoundException.class).isThrownBy(() -> service.getGame(unknown));
		assertThatExceptionOfType(GameNotFoundException.class).isThrownBy(() -> service.choose(unknown, 0));
	}
}
