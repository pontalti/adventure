package com.adventure.domain.book;

import static com.adventure.domain.TestBooks.begin;
import static com.adventure.domain.TestBooks.book;
import static com.adventure.domain.TestBooks.end;
import static com.adventure.domain.TestBooks.go;
import static com.adventure.domain.TestBooks.node;
import static com.adventure.domain.TestBooks.validBook;
import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

import com.adventure.domain.book.BookViolation.Rule;

class BookValidatorTest {

	@Test
	void valid_book_has_no_violations() {
		assertThat(BookValidator.validate(validBook())).isEmpty();
		assertThat(validBook().isValid()).isTrue();
	}

	@Test
	void book_without_beginning_is_invalid() {
		var book = book(node(1, go(2)), end(2));

		assertThat(rulesOf(book)).containsExactly(Rule.NO_BEGINNING);
	}

	@Test
	void book_with_more_than_one_beginning_is_invalid() {
		var book = book(begin(1, go(3)), begin(2, go(3)), end(3));

		assertThat(rulesOf(book)).containsExactly(Rule.MULTIPLE_BEGINNINGS);
	}

	@Test
	void book_without_ending_is_invalid() {
		var book = book(begin(1, go(2)), node(2, go(1)));

		assertThat(rulesOf(book)).containsExactly(Rule.NO_ENDING);
	}

	@Test
	void book_with_several_endings_is_valid() {
		var book = book(begin(1, go(2), go(3)), end(2), end(3));

		assertThat(book.isValid()).isTrue();
	}

	@Test
	void option_pointing_to_missing_section_is_invalid() {
		var book = book(begin(1, go(2), go(999)), end(2));

		var violations = BookValidator.validate(book);

		assertThat(violations).singleElement().satisfies(violation -> {
			assertThat(violation.rule()).isEqualTo(Rule.INVALID_NEXT_SECTION);
			assertThat(violation.message()).contains("Section 1", "option 2", "999");
		});
	}

	@Test
	void non_ending_section_without_options_is_invalid_even_if_unreachable() {
		var book = book(begin(1, go(2)), end(2), node(666));

		assertThat(rulesOf(book)).containsExactly(Rule.NON_ENDING_SECTION_WITHOUT_OPTIONS);
	}

	@Test
	void duplicate_section_ids_are_invalid() {
		var book = book(begin(1, go(2)), end(2), end(2));

		assertThat(rulesOf(book)).containsExactly(Rule.DUPLICATE_SECTION_ID);
	}

	@Test
	void empty_book_reports_missing_beginning_and_ending() {
		var book = book();

		assertThat(rulesOf(book)).containsExactlyInAnyOrder(Rule.NO_BEGINNING, Rule.NO_ENDING);
	}

	@Test
	void all_violations_are_collected() {
		var book = book(begin(1, go(999)), node(666));

		assertThat(rulesOf(book)).containsExactlyInAnyOrder(
				Rule.NO_ENDING, Rule.INVALID_NEXT_SECTION, Rule.NON_ENDING_SECTION_WITHOUT_OPTIONS);
	}

	private static java.util.List<Rule> rulesOf(Book book) {
		return BookValidator.validate(book).stream().map(BookViolation::rule).toList();
	}
}
