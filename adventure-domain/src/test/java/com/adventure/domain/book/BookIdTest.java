package com.adventure.domain.book;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalArgumentException;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BookIdTest {

	@ParameterizedTest
	@CsvSource({
			"the-prisoner.json, the-prisoner",
			"Pirates-Jade-Sea.JSON, pirates-jade-sea",
			"The Prisoner (v2).json, the-prisoner-v2",
			"  my_book .json , my-book",
			"C:\\\\Users\\\\me\\\\quest.json, quest",
			"../../etc/passwd, passwd",
			"dragon-quest, dragon-quest" })
	void derives_a_safe_slug_from_a_file_name(String fileName, String expected) {
		assertThat(BookId.fromFileName(fileName)).isEqualTo(new BookId(expected));
	}

	@Test
	void rejects_a_file_name_without_usable_characters() {
		assertThatIllegalArgumentException().isThrownBy(() -> BookId.fromFileName("***.json"));
		assertThatIllegalArgumentException().isThrownBy(() -> BookId.fromFileName(".json"));
	}

	@Test
	void rejects_a_blank_id() {
		assertThatIllegalArgumentException().isThrownBy(() -> new BookId(" "));
	}
}
