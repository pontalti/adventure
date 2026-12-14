package com.adventure.adapter.out.persistence.s3;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatIllegalStateException;

import java.io.IOException;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookMetadata;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;

import tools.jackson.databind.json.JsonMapper;

class S3BookRepositoryTest {

	private static final String BUCKET = "adventure-books";

	private final FakeS3Client s3 = new FakeS3Client();

	private static S3BookStorageProperties properties(boolean seed, Duration startupTimeout) {
		return new S3BookStorageProperties(URI.create("http://fake-s3:9000"), "us-east-1", "key", "secret", BUCKET,
				"books/", seed, startupTimeout);
	}

	private S3BookRepository repository(S3BookStorageProperties properties) {
		return new S3BookRepository(s3, JsonMapper.builder().build(), properties,
				new PathMatchingResourcePatternResolver(), "classpath:test-books/*.json",
				"classpath:test-book-metadata.json");
	}

	private S3BookRepository repository() {
		return repository(properties(true, Duration.ofSeconds(5)));
	}

	private static Book uploadedBook() {
		return new Book(new BookId("uploaded"), "Uploaded", "Someone", Difficulty.HARD, List.of(
				new Section(1, "Start", SectionType.BEGIN, List.of(com.adventure.domain.book.Option.to("Go", 2))),
				new Section(2, "End", SectionType.END, List.of())),
				new BookMetadata("Sent by a player.", "Horror", List.of("Night")));
	}

	@Test
	void creates_the_bucket_and_seeds_it_with_the_provided_files_as_they_are() throws IOException {
		repository();

		assertThat(s3.hasBucket(BUCKET)).isTrue();
		assertThat(s3.keys(BUCKET)).containsExactlyInAnyOrder("books/the-prisoner.json", "books/empty.json",
				"books/unknown-difficulty.json", "books/extra-fields.json");
		assertThat(s3.object(BUCKET, "books/the-prisoner.json"))
				.isEqualTo(new ClassPathResource("test-books/the-prisoner.json").getContentAsByteArray());
		assertThat(s3.object(BUCKET, "books/empty.json")).isEmpty();
	}

	@Test
	void loads_the_books_with_the_same_rules_as_the_file_storage() {
		var repository = repository();

		// empty and unreadable files are skipped, as in file storage
		assertThat(repository.findAll()).extracting(Book::id)
				.containsExactlyInAnyOrder(new BookId("the-prisoner"), new BookId("extra-fields"));
		assertThat(repository.findById(new BookId("the-prisoner")).orElseThrow().section(500)).isPresent();
	}

	@Test
	void applies_the_metadata_file() {
		var prisoner = repository().findById(new BookId("the-prisoner")).orElseThrow();

		assertThat(prisoner.metadata().findCategory()).contains("Mystery");
	}

	@Test
	void does_not_seed_a_bucket_that_already_has_books() {
		s3.putDirectly(BUCKET, "books/already-there.json", """
				{"title": "Already there", "author": "x", "difficulty": "EASY", "sections": []}
				""".getBytes(StandardCharsets.UTF_8));

		var repository = repository();

		assertThat(repository.findAll()).extracting(Book::title).containsExactly("Already there");
		assertThat(s3.keys(BUCKET)).containsExactly("books/already-there.json");
	}

	@Test
	void seeding_can_be_disabled() {
		var repository = repository(properties(false, Duration.ofSeconds(5)));

		assertThat(repository.findAll()).isEmpty();
		assertThat(s3.keys(BUCKET)).isEmpty();
	}

	@Test
	void saves_an_uploaded_book_in_the_bucket() {
		var repository = repository();

		repository.save(uploadedBook());

		assertThat(repository.findById(new BookId("uploaded"))).contains(uploadedBook());
		assertThat(new String(s3.object(BUCKET, "books/uploaded.json"), StandardCharsets.UTF_8))
				.contains("\"title\":\"Uploaded\"", "\"category\":\"Horror\"");
	}

	@Test
	void reloads_uploaded_books_after_a_restart_without_seeding_again() {
		repository().save(uploadedBook());

		var restarted = repository();

		assertThat(restarted.findById(new BookId("uploaded"))).contains(uploadedBook());
		assertThat(restarted.findAll()).hasSize(3);
	}

	@Test
	void waits_for_the_object_store_to_be_up() {
		s3.unavailableFor(2);

		var repository = repository(properties(true, Duration.ofSeconds(30)));

		assertThat(s3.listBucketsCalls()).isEqualTo(3);
		assertThat(repository.findAll()).hasSize(2);
	}

	@Test
	void gives_up_when_the_object_store_never_answers() {
		s3.unavailableFor(Integer.MAX_VALUE);

		assertThatIllegalStateException()
				.isThrownBy(() -> repository(properties(true, Duration.ZERO)))
				.withMessageContaining("http://fake-s3:9000");
	}
}
