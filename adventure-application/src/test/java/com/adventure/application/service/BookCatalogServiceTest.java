package com.adventure.application.service;

import static com.adventure.application.support.Books.crystalCaverns;
import static com.adventure.application.support.Books.piratesOfTheJadeSea;
import static com.adventure.application.support.Books.thePrisoner;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import org.junit.jupiter.api.Test;

import com.adventure.application.exception.BookNotFoundException;
import com.adventure.application.port.in.BookOverview;
import com.adventure.application.port.in.BookQuery;
import com.adventure.application.support.FakeBookRepository;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookViolation;
import com.adventure.domain.book.Difficulty;

class BookCatalogServiceTest {

	private final BookCatalogService service = new BookCatalogService(
			new FakeBookRepository(thePrisoner(), piratesOfTheJadeSea(), crystalCaverns()));

	@Test
	void lists_all_books_sorted_by_title() {
		var books = service.listBooks(BookQuery.all());

		assertThat(books).extracting(BookOverview::title)
				.containsExactly("Pirates of the Jade Sea", "The Crystal Caverns", "The Prisoner");
	}

	@Test
	void searches_title_ignoring_case() {
		var books = service.listBooks(new BookQuery("  CRYSTAL ", null));

		assertThat(books).extracting(BookOverview::title).containsExactly("The Crystal Caverns");
	}

	@Test
	void searches_author() {
		var books = service.listBooks(new BookQuery("fuego", null));

		assertThat(books).extracting(BookOverview::title).containsExactly("The Prisoner");
	}

	@Test
	void filters_by_difficulty() {
		var books = service.listBooks(new BookQuery(null, Difficulty.MEDIUM));

		assertThat(books).extracting(BookOverview::title).containsExactly("Pirates of the Jade Sea");
	}

	@Test
	void combines_search_and_difficulty() {
		assertThat(service.listBooks(new BookQuery("the", Difficulty.HARD)))
				.extracting(BookOverview::title).containsExactly("The Prisoner");
		assertThat(service.listBooks(new BookQuery("crystal", Difficulty.HARD))).isEmpty();
	}

	@Test
	void lists_invalid_books_with_their_violations() {
		var pirates = service.getBook(new BookId("pirates-jade-sea"));

		assertThat(pirates.playable()).isFalse();
		assertThat(pirates.violations()).extracting(BookViolation::rule).containsExactlyInAnyOrder(
				BookViolation.Rule.NO_ENDING, BookViolation.Rule.INVALID_NEXT_SECTION);
	}

	@Test
	void exposes_book_details() {
		var crystal = service.getBook(new BookId("crystal-caverns"));

		assertThat(crystal.playable()).isTrue();
		assertThat(crystal.author()).isEqualTo("Evelyn Stormrider");
		assertThat(crystal.sectionCount()).isEqualTo(4);
	}

	@Test
	void fails_when_book_does_not_exist() {
		assertThatExceptionOfType(BookNotFoundException.class)
				.isThrownBy(() -> service.getBook(new BookId("unknown")));
	}

	@Test
	void filters_by_category_ignoring_case() {
		var books = service.listBooks(new BookQuery(null, null, "fantasy"));

		assertThat(books).extracting(BookOverview::title).containsExactly("The Crystal Caverns");
	}

	@Test
	void searches_tags_and_category() {
		assertThat(service.listBooks(new BookQuery("puzzle", null))).extracting(BookOverview::title)
				.containsExactly("The Prisoner");
		assertThat(service.listBooks(new BookQuery("myst", null))).extracting(BookOverview::title)
				.containsExactly("The Prisoner");
	}

	@Test
	void books_without_metadata_never_match_a_category() {
		assertThat(service.listBooks(new BookQuery(null, null, "Adventure"))).isEmpty();
	}

	@Test
	void exposes_metadata_and_reading_time() {
		var crystal = service.getBook(new BookId("crystal-caverns"));

		assertThat(crystal.description()).isEqualTo("Deep beneath the mountains.");
		assertThat(crystal.category()).isEqualTo("Fantasy");
		assertThat(crystal.tags()).containsExactly("Magic", "Underground", "Crystals");
		assertThat(crystal.estimatedMinutes()).isPositive();
	}

	@Test
	void books_without_metadata_have_empty_values() {
		var pirates = service.getBook(new BookId("pirates-jade-sea"));

		assertThat(pirates.description()).isEmpty();
		assertThat(pirates.category()).isNull();
		assertThat(pirates.tags()).isEmpty();
	}
}
