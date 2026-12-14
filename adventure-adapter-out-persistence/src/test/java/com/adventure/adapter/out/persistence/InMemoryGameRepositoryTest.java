package com.adventure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.adventure.domain.book.BookId;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;
import com.adventure.domain.game.GameStatus;
import com.adventure.domain.game.Health;

class InMemoryGameRepositoryTest {

	private final InMemoryGameRepository repository = new InMemoryGameRepository();

	@Test
	void saves_and_finds_a_game() {
		var game = GameSession.restore(GameId.newId(), new BookId("book"), 1, Health.initial(),
				GameStatus.IN_PROGRESS, List.of(1), null);

		repository.save(game);

		assertThat(repository.findById(game.id())).containsSame(game);
		assertThat(repository.findById(GameId.newId())).isEmpty();
	}
}
