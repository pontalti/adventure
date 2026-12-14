package com.adventure.adapter.out.persistence.json;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookViolation;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;

import tools.jackson.databind.json.JsonMapper;

class JsonBookReaderTest {

	private final JsonBookReader reader = new JsonBookReader(JsonMapper.builder().build());

	@Test
	void reads_a_book_whose_ids_mix_numbers_and_strings() {
		var book = reader.read(new ClassPathResource("test-books/the-prisoner.json")).orElseThrow();

		assertThat(book.id()).isEqualTo(new BookId("the-prisoner"));
		assertThat(book.title()).isEqualTo("The Prisoner");
		assertThat(book.difficulty()).isEqualTo(Difficulty.HARD);
		assertThat(book.section(500)).isPresent();
		assertThat(book.section(1000)).hasValueSatisfying(section -> assertThat(section.isEnding()).isTrue());
	}

	@Test
	void reads_consequence_values_given_as_strings() {
		var book = reader.read(new ClassPathResource("test-books/the-prisoner.json")).orElseThrow();

		var consequence = book.section(20).orElseThrow().options().getFirst().consequence();
		assertThat(consequence.type()).isEqualTo(ConsequenceType.LOSE_HEALTH);
		assertThat(consequence.value()).isEqualTo(6);
	}

	@Test
	void loads_structurally_invalid_books_so_they_can_be_reported() {
		var book = reader.read(new ClassPathResource("test-books/the-prisoner.json")).orElseThrow();

		assertThat(book.validate()).extracting(BookViolation::rule)
				.containsExactly(BookViolation.Rule.NON_ENDING_SECTION_WITHOUT_OPTIONS);
	}

	@Test
	void ignores_unknown_fields_and_accepts_lowercase_enums() {
		var book = reader.read(new ClassPathResource("test-books/extra-fields.json")).orElseThrow();

		assertThat(book.difficulty()).isEqualTo(Difficulty.EASY);
		assertThat(book.isValid()).isTrue();
		assertThat(book.section(1).orElseThrow().options().getFirst().consequence().value()).isEqualTo(2);
	}

	@Test
	void skips_an_empty_file() {
		assertThat(reader.read(new ClassPathResource("test-books/empty.json"))).isEmpty();
	}

	@Test
	void skips_a_file_with_an_unknown_difficulty() {
		assertThat(reader.read(new ClassPathResource("test-books/unknown-difficulty.json"))).isEmpty();
	}

	@Test
	void skips_a_missing_file() {
		assertThat(reader.read(new ClassPathResource("test-books/does-not-exist.json"))).isEmpty();
	}

	@Test
	void derives_the_book_id_from_the_file_name() {
		assertThat(JsonBookReader.bookIdOf("Pirates-Jade-Sea.JSON")).isEqualTo(new BookId("pirates-jade-sea"));
	}

	@Test
	void reads_the_optional_metadata_of_a_book_file() {
		var book = reader.read(new ClassPathResource("test-books/extra-fields.json")).orElseThrow();

		assertThat(book.metadata().description()).isEqualTo("A book carrying its own metadata.");
		assertThat(book.metadata().findCategory()).contains("Fantasy");
		assertThat(book.metadata().tags()).containsExactly("Test", "Potion");
	}

	@Test
	void a_book_file_without_metadata_has_none() {
		var book = reader.read(new ClassPathResource("test-books/the-prisoner.json")).orElseThrow();

		assertThat(book.metadata().description()).isEmpty();
		assertThat(book.metadata().findCategory()).isEmpty();
	}

	@Test
	void reads_the_metadata_file_and_drops_null_entries() {
		var metadata = reader.readMetadata(new ClassPathResource("test-book-metadata.json"));

		assertThat(metadata).containsOnlyKeys("the-prisoner", "extra-fields", "unknown-book");
	}
}
