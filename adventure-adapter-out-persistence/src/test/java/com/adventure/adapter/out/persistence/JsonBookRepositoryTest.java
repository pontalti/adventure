package com.adventure.adapter.out.persistence;

import static org.assertj.core.api.Assertions.assertThat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookMetadata;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;

import tools.jackson.databind.json.JsonMapper;

class JsonBookRepositoryTest {

	@TempDir
	private Path uploads;

	private JsonBookRepository repository;

	@BeforeEach
	void setUp() {
		repository = repository("classpath:test-book-metadata.json");
	}

	private JsonBookRepository repository(String metadataLocation) {
		return new JsonBookRepository(new PathMatchingResourcePatternResolver(), JsonMapper.builder().build(),
				"classpath:test-books/*.json", metadataLocation, uploads.toString());
	}

	private static Book uploadedBook() {
		return new Book(new BookId("uploaded"), "Uploaded", "Someone", Difficulty.HARD, List.of(
				new Section(1, "Start", SectionType.BEGIN, List.of(new Option("Risky", 2,
						new Consequence(ConsequenceType.LOSE_HEALTH, 3, "Ouch")))),
				new Section(2, "End", SectionType.END, List.of())),
				new BookMetadata("Sent by a player.", "Horror", List.of("Night")));
	}

	@Test
	void loads_readable_files_and_skips_broken_ones() {
		assertThat(repository.findAll()).extracting(Book::id).containsExactlyInAnyOrder(
				new BookId("the-prisoner"), new BookId("extra-fields"));
	}

	@Test
	void finds_a_book_by_id() {
		assertThat(repository.findById(new BookId("the-prisoner"))).isPresent();
		assertThat(repository.findById(new BookId("empty"))).isEmpty();
	}

	@Test
	void adds_the_metadata_from_the_metadata_file() {
		var prisoner = repository.findById(new BookId("the-prisoner")).orElseThrow();

		assertThat(prisoner.metadata().description()).isEqualTo("Escape the cell.");
		assertThat(prisoner.metadata().findCategory()).contains("Mystery");
		assertThat(prisoner.metadata().tags()).containsExactly("Escape", "Puzzle");
	}

	@Test
	void the_metadata_file_overrides_the_metadata_of_a_book_file() {
		var book = repository.findById(new BookId("extra-fields")).orElseThrow();

		assertThat(book.metadata().description()).isEqualTo("Overridden by the metadata file.");
		assertThat(book.metadata().findCategory()).contains("Adventure");
	}

	@Test
	void keeps_the_metadata_of_a_book_file_when_there_is_no_metadata_file() {
		var book = repository("").findById(new BookId("extra-fields")).orElseThrow();

		assertThat(book.metadata().findCategory()).contains("Fantasy");
		assertThat(book.metadata().tags()).containsExactly("Test", "Potion");
	}

	@Test
	void a_missing_or_broken_metadata_file_does_not_prevent_loading() {
		assertThat(repository("classpath:does-not-exist.json").findAll()).hasSize(2);
		assertThat(repository("classpath:broken-metadata.json").findAll()).hasSize(2);
		assertThat(repository("classpath:broken-metadata.json").findById(new BookId("the-prisoner")).orElseThrow()
				.metadata()).isEqualTo(BookMetadata.EMPTY);
	}

	@Test
	void saves_an_uploaded_book_and_serves_it_at_once() {
		repository.save(uploadedBook());

		assertThat(repository.findById(new BookId("uploaded"))).contains(uploadedBook());
		assertThat(uploads.resolve("uploaded.json")).isRegularFile();
		assertThat(uploads).isDirectoryNotContaining("glob:**.tmp");
	}

	@Test
	void reloads_uploaded_books_after_a_restart() {
		repository.save(uploadedBook());

		var restarted = repository("classpath:test-book-metadata.json");

		assertThat(restarted.findById(new BookId("uploaded"))).contains(uploadedBook());
		assertThat(restarted.findAll()).hasSize(3);
	}

	@Test
	void an_uploaded_file_cannot_replace_a_provided_book() throws Exception {
		Files.writeString(uploads.resolve("the-prisoner.json"), """
				{"title": "Impostor", "author": "x", "difficulty": "EASY", "sections": []}
				""");

		var restarted = repository("");

		assertThat(restarted.findById(new BookId("the-prisoner")).orElseThrow().title()).isEqualTo("The Prisoner");
	}

	@Test
	void creates_the_upload_directory_on_first_save() {
		var nested = uploads.resolve("data/books");
		var repository = new JsonBookRepository(new PathMatchingResourcePatternResolver(),
				JsonMapper.builder().build(), "classpath:test-books/*.json", "", nested.toString());

		repository.save(uploadedBook());

		assertThat(nested.resolve("uploaded.json")).isRegularFile();
	}
}
