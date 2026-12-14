package com.adventure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;
import com.adventure.domain.game.GameStatus;

import tools.jackson.databind.json.JsonMapper;

class FileGameRepositoryTest {

	/** 1 → 20 (lose 4) → 100 (END). */
	private static final Book BOOK = new Book(new BookId("demo"), "Demo", "Tester", Difficulty.EASY, List.of(
			new Section(1, "Start", SectionType.BEGIN, List.of(new Option("Risky way", 20,
					new Consequence(ConsequenceType.LOSE_HEALTH, 4, "Ouch")))),
			new Section(20, "Middle", SectionType.NODE, List.of(Option.to("Finish", 100))),
			new Section(100, "End", SectionType.END, List.of())));

	@TempDir
	private Path directory;

	private FileGameRepository repository() {
		return new FileGameRepository(JsonMapper.builder().build(), directory.toString());
	}

	@Test
	void saves_a_game_as_one_json_file() {
		var game = GameSession.start(GameId.newId(), BOOK);

		repository().save(game);

		assertThat(directory.resolve(game.id() + ".json")).isRegularFile();
		assertThat(directory).isDirectoryNotContaining("glob:**.tmp");
	}

	@Test
	void restores_the_full_state_after_a_restart() {
		var game = GameSession.start(GameId.newId(), BOOK);
		game.choose(BOOK, 0);
		repository().save(game);

		// A new instance reads the same directory, as after an application restart
		var restored = repository().findById(game.id()).orElseThrow();

		assertThat(restored.id()).isEqualTo(game.id());
		assertThat(restored.bookId()).isEqualTo(BOOK.id());
		assertThat(restored.currentSectionId()).isEqualTo(20);
		assertThat(restored.health().points()).isEqualTo(6);
		assertThat(restored.status()).isEqualTo(GameStatus.IN_PROGRESS);
		assertThat(restored.path()).containsExactly(1, 20);
		assertThat(restored.lastConsequence()).hasValueSatisfying(consequence -> {
			assertThat(consequence.type()).isEqualTo(ConsequenceType.LOSE_HEALTH);
			assertThat(consequence.value()).isEqualTo(4);
			assertThat(consequence.text()).isEqualTo("Ouch");
		});
	}

	@Test
	void a_restored_game_can_be_played_on() {
		var game = GameSession.start(GameId.newId(), BOOK);
		game.choose(BOOK, 0);
		repository().save(game);

		var restored = repository().findById(game.id()).orElseThrow();
		restored.choose(BOOK, 0);

		assertThat(restored.status()).isEqualTo(GameStatus.COMPLETED);
		assertThat(restored.lastConsequence()).isEmpty();
	}

	@Test
	void overwrites_the_previous_save() {
		var repository = repository();
		var game = GameSession.start(GameId.newId(), BOOK);
		repository.save(game);
		game.choose(BOOK, 0);

		repository.save(game);

		assertThat(repository.findById(game.id()).orElseThrow().currentSectionId()).isEqualTo(20);
		assertThat(directory).isDirectoryContaining("glob:**.json");
	}

	@Test
	void does_not_find_an_unknown_game() {
		assertThat(repository().findById(GameId.newId())).isEmpty();
	}

	@Test
	void ignores_a_corrupted_file() throws IOException {
		var id = GameId.newId();
		Files.writeString(directory.resolve(id + ".json"), "{ not json");

		assertThat(repository().findById(id)).isEmpty();
	}

	@Test
	void ignores_a_file_with_an_invalid_state() throws IOException {
		var id = GameId.newId();
		Files.writeString(directory.resolve(id + ".json"), """
				{"gameId": "%s", "bookId": "demo", "currentSectionId": 1, "health": -3,
				 "status": "IN_PROGRESS", "path": [1]}
				""".formatted(id));

		assertThat(repository().findById(id)).isEmpty();
	}

	@Test
	void creates_the_directory_when_missing() {
		var nested = directory.resolve("data/games");

		new FileGameRepository(JsonMapper.builder().build(), nested.toString());

		assertThat(nested).isDirectory();
	}
}
