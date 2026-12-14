package com.adventure.application.service;

import static com.adventure.application.support.Books.crystalCaverns;
import static com.adventure.application.support.Books.piratesOfTheJadeSea;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatExceptionOfType;

import java.nio.charset.StandardCharsets;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.adventure.application.exception.DuplicateBookException;
import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.application.port.in.NewBook;
import com.adventure.application.support.FakeBookParser;
import com.adventure.application.support.FakeBookRepository;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookMetadata;
import com.adventure.domain.book.BookViolation;

class AddBookServiceTest {

	private static final byte[] CONTENT = "{...}".getBytes(StandardCharsets.UTF_8);

	private final FakeBookRepository books = new FakeBookRepository(crystalCaverns());

	/** The parsed book takes the id it is given, like the real parser. */
	private final FakeBookParser parser = new FakeBookParser(id -> rename(crystalCaverns(), id));

	private final AddBookService service = new AddBookService(books, parser);

	private static Book rename(Book book, BookId id) {
		return new Book(id, book.title(), book.author(), book.difficulty(), book.sections(), book.metadata());
	}

	@Test
	void adds_a_book_with_an_id_derived_from_the_file_name() {
		var added = service.addBook(new NewBook("My New Quest.json", CONTENT, null));

		assertThat(added.id()).isEqualTo(new BookId("my-new-quest"));
		assertThat(added.playable()).isTrue();
		assertThat(books.findById(new BookId("my-new-quest"))).isPresent();
	}

	@Test
	void adds_a_book_that_breaks_the_rules_and_reports_it() {
		var service = new AddBookService(books, new FakeBookParser(id -> rename(piratesOfTheJadeSea(), id)));

		var added = service.addBook(new NewBook("broken.json", CONTENT, null));

		assertThat(added.playable()).isFalse();
		assertThat(added.violations()).extracting(BookViolation::rule)
				.contains(BookViolation.Rule.INVALID_NEXT_SECTION);
		assertThat(books.findById(new BookId("broken"))).isPresent();
	}

	@Test
	void form_metadata_takes_precedence_field_by_field() {
		var form = new BookMetadata("", "Mystery", List.of("New"));

		var added = service.addBook(new NewBook("quest.json", CONTENT, form));

		assertThat(added.category()).isEqualTo("Mystery");
		assertThat(added.tags()).containsExactly("New");
		// not given in the form: kept from the file
		assertThat(added.description()).isEqualTo("Deep beneath the mountains.");
	}

	@Test
	void refuses_a_book_whose_id_already_exists() {
		assertThatExceptionOfType(DuplicateBookException.class)
				.isThrownBy(() -> service.addBook(new NewBook("Crystal-Caverns.json", CONTENT, null)))
				.withMessageContaining("crystal-caverns");
		assertThat(parser.calls()).isZero();
	}

	@Test
	void refuses_a_file_that_is_not_a_book() {
		var notABook = "not a book".getBytes(StandardCharsets.UTF_8);

		assertThatExceptionOfType(InvalidBookFileException.class)
				.isThrownBy(() -> service.addBook(new NewBook("quest.json", notABook, null)));
		assertThat(books.findById(new BookId("quest"))).isEmpty();
	}

	@Test
	void refuses_a_file_name_without_usable_characters() {
		assertThatExceptionOfType(InvalidBookFileException.class)
				.isThrownBy(() -> service.addBook(new NewBook("***.json", CONTENT, null)));
	}
}
