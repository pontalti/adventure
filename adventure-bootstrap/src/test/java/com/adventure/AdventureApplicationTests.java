package com.adventure;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import com.adventure.adapter.out.persistence.FileGameRepository;
import com.adventure.application.port.in.BookOverview;
import com.adventure.application.port.in.BookQuery;
import com.adventure.application.port.in.ListBooksUseCase;
import com.adventure.application.port.out.GameRepository;

/**
 * Starts the whole application against the real book files.
 */
// Saved games and uploaded books go to the build folder, not to the developer's data/ directory
@SpringBootTest(properties = { "adventure.games.directory=target/test-games",
		"adventure.books.upload-directory=target/test-uploads/${random.uuid}" })
class AdventureApplicationTests {

	@Autowired
	private ListBooksUseCase listBooks;

	@Autowired
	private GameRepository gameRepository;

	@Test
	void loads_the_book_files_and_skips_the_empty_one() {
		var books = listBooks.listBooks(BookQuery.all());

		assertThat(books).extracting(BookOverview::title).containsExactly(
				"Pirates of the Jade Sea", "The Crystal Caverns", "The Lost Temple", "The Prisoner");
	}

	@Test
	void only_the_demo_book_is_playable() {
		// Every provided book breaks at least one rule (see README / clarification e-mail);
		// demo-lost-temple.json is our own valid book so the game can be played
		assertThat(listBooks.listBooks(BookQuery.all()))
				.filteredOn(BookOverview::playable)
				.extracting(BookOverview::title)
				.containsExactly("The Lost Temple");
	}

	@Test
	void stores_games_in_files_by_default() {
		assertThat(gameRepository).isInstanceOf(FileGameRepository.class);
	}

	@Test
	void adds_the_metadata_kept_apart_from_the_book_files() {
		var crystal = listBooks.listBooks(new BookQuery("", null, "Fantasy"));

		assertThat(crystal).singleElement().satisfies(book -> {
			assertThat(book.title()).isEqualTo("The Crystal Caverns");
			assertThat(book.tags()).containsExactly("Magic", "Underground", "Crystals");
			assertThat(book.description()).startsWith("Deep beneath the mountains");
		});
	}
}
