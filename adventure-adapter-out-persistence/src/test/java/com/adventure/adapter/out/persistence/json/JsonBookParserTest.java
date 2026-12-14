package com.adventure.adapter.out.persistence.json;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;

import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookViolation;

import tools.jackson.databind.json.JsonMapper;

class JsonBookParserTest {

	private static final BookId ID = new BookId("uploaded");

	private final JsonBookParser parser = new JsonBookParser(JsonMapper.builder().build());

	private static byte[] file(String name) throws IOException {
		return new ClassPathResource("test-books/" + name).getContentAsByteArray();
	}

	private static byte[] text(String content) {
		return content.getBytes(StandardCharsets.UTF_8);
	}

	@Test
	void parses_a_provided_book_with_the_given_id() throws IOException {
		var book = parser.parse(ID, file("the-prisoner.json"));

		assertThat(book.id()).isEqualTo(ID);
		assertThat(book.title()).isEqualTo("The Prisoner");
	}

	@Test
	void keeps_structural_problems_for_the_domain_to_report() throws IOException {
		var book = parser.parse(ID, file("the-prisoner.json"));

		assertThat(book.validate()).extracting(BookViolation::rule)
				.containsExactly(BookViolation.Rule.NON_ENDING_SECTION_WITHOUT_OPTIONS);
	}

	@Test
	void reads_the_metadata_the_file_carries() throws IOException {
		var book = parser.parse(ID, file("extra-fields.json"));

		assertThat(book.metadata().findCategory()).contains("Fantasy");
	}

	@Test
	void refuses_an_empty_file() {
		assertThatExceptionOfType(InvalidBookFileException.class)
				.isThrownBy(() -> parser.parse(ID, new byte[0]))
				.withMessage("The file is empty");
		assertThatExceptionOfType(InvalidBookFileException.class)
				.isThrownBy(() -> parser.parse(ID, text("  \n ")));
	}

	@Test
	void refuses_malformed_json() {
		assertThatExceptionOfType(InvalidBookFileException.class)
				.isThrownBy(() -> parser.parse(ID, text("{ \"title\": ")))
				.withMessageStartingWith("The file is not valid JSON");
	}

	@Test
	void refuses_json_that_is_not_a_book() throws IOException {
		assertThatExceptionOfType(InvalidBookFileException.class)
				.isThrownBy(() -> parser.parse(ID, file("unknown-difficulty.json")))
				.withMessageContaining("difficulty");
		assertThatExceptionOfType(InvalidBookFileException.class)
				.isThrownBy(() -> parser.parse(ID, text("{\"author\": \"x\", \"difficulty\": \"EASY\"}")))
				.withMessageContaining("title");
	}
}
