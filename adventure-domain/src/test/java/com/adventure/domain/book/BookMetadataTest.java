package com.adventure.domain.book;

import static com.adventure.domain.TestBooks.validBook;
import static org.assertj.core.api.Assertions.assertThat;

import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;

class BookMetadataTest {

	@Test
	void normalises_missing_values() {
		var metadata = new BookMetadata(null, "  ", null);

		assertThat(metadata.description()).isEmpty();
		assertThat(metadata.findCategory()).isEmpty();
		assertThat(metadata.tags()).isEmpty();
	}

	@Test
	void trims_and_deduplicates_tags() {
		var metadata = new BookMetadata(" Blurb ", " Fantasy ", Arrays.asList("Magic", " Magic ", "", null, "Caves"));

		assertThat(metadata.description()).isEqualTo("Blurb");
		assertThat(metadata.findCategory()).contains("Fantasy");
		assertThat(metadata.tags()).containsExactly("Magic", "Caves");
	}

	@Test
	void a_book_without_metadata_gets_the_empty_one() {
		assertThat(validBook().metadata()).isEqualTo(BookMetadata.EMPTY);
	}

	@Test
	void metadata_can_be_added_to_a_book() {
		var metadata = new BookMetadata("Blurb", "Fantasy", List.of("Magic"));

		var book = validBook().withMetadata(metadata);

		assertThat(book.metadata()).isEqualTo(metadata);
		assertThat(book.sections()).isEqualTo(validBook().sections());
	}

	@Test
	void falls_back_field_by_field() {
		var form = new BookMetadata("", "Mystery", List.of());
		var file = new BookMetadata("From the file", "Fantasy", List.of("Magic"));

		var merged = form.orElse(file);

		assertThat(merged.description()).isEqualTo("From the file");
		assertThat(merged.findCategory()).contains("Mystery");
		assertThat(merged.tags()).containsExactly("Magic");
	}
}
