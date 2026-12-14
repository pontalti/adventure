package com.adventure.domain.book;

import static com.adventure.domain.TestBooks.book;
import static com.adventure.domain.TestBooks.end;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;

import org.junit.jupiter.api.Test;

class ReadingTimeTest {

	private static String words(int count) {
		return "word ".repeat(count);
	}

	@Test
	void a_tiny_book_takes_at_least_one_minute() {
		assertThat(ReadingTime.estimatedMinutes(book(end(1)))).isEqualTo(1);
	}

	@Test
	void an_empty_book_takes_at_least_one_minute() {
		assertThat(ReadingTime.estimatedMinutes(book())).isEqualTo(1);
	}

	@Test
	void counts_section_texts_choices_and_decisions() {
		// 600 words in texts + 400 in choices = 1000 words → 5 min; 4 decisions → +1 min
		var sections = List.of(
				new Section(1, words(150), SectionType.BEGIN, List.of(Option.to(words(100), 2))),
				new Section(2, words(150), SectionType.NODE, List.of(Option.to(words(100), 3))),
				new Section(3, words(150), SectionType.NODE, List.of(Option.to(words(100), 4))),
				new Section(4, "", SectionType.NODE, List.of(Option.to(words(100), 5))),
				new Section(5, words(150), SectionType.END, List.of()));

		assertThat(ReadingTime.estimatedMinutes(book(sections.toArray(Section[]::new)))).isEqualTo(6);
	}

	@Test
	void rounds_up() {
		var book = book(new Section(1, words(201), SectionType.END, List.of()));

		assertThat(ReadingTime.estimatedMinutes(book)).isEqualTo(2);
	}
}
