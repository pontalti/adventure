package com.adventure.adapter.out.persistence.s3;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.time.Duration;
import java.util.List;

import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;

import software.amazon.awssdk.services.s3.S3Client;
import tools.jackson.databind.json.JsonMapper;

/**
 * The S3 adapter against a real RustFS (same image as docker-compose.yml).
 * Skipped when Docker is not available, e.g. inside the backend image build.
 */
@Testcontainers(disabledWithoutDocker = true)
class S3BookRepositoryRustFsTest {

	private static final String ACCESS_KEY = "test-access-key";
	private static final String SECRET_KEY = "test-secret-key";

	@Container
	private static final GenericContainer<?> RUSTFS = new GenericContainer<>(DockerImageName.parse("rustfs/rustfs:1.0.6"))
			.withEnv("RUSTFS_ACCESS_KEY", ACCESS_KEY)
			.withEnv("RUSTFS_SECRET_KEY", SECRET_KEY)
			.withEnv("RUSTFS_VOLUMES", "/data")
			.withExposedPorts(9000)
			.waitingFor(Wait.forHttp("/health").forPort(9000).forStatusCode(200))
			.withStartupTimeout(Duration.ofMinutes(2));

	private static S3BookStorageProperties properties;
	private static S3Client s3;

	@BeforeAll
	static void connect() {
		properties = new S3BookStorageProperties(
				URI.create("http://" + RUSTFS.getHost() + ":" + RUSTFS.getMappedPort(9000)), "us-east-1",
				ACCESS_KEY, SECRET_KEY, "adventure-books", "books/", true, Duration.ofSeconds(30));
		s3 = new S3StorageConfiguration().s3Client(properties);
	}

	@AfterAll
	static void disconnect() {
		s3.close();
	}

	private static S3BookRepository repository() {
		return new S3BookRepository(s3, JsonMapper.builder().build(), properties,
				new PathMatchingResourcePatternResolver(), "classpath:test-books/*.json",
				"classpath:test-book-metadata.json");
	}

	@Test
	void seeds_saves_and_reloads_books_in_rustfs() {
		var repository = repository();
		assertThat(repository.findAll()).extracting(Book::id)
				.contains(new BookId("the-prisoner"), new BookId("extra-fields"));

		var uploaded = new Book(new BookId("rustfs-upload"), "Stored in RustFS", "Tester", Difficulty.EASY,
				List.of(new Section(1, "Start", SectionType.BEGIN, List.of(Option.to("Finish", 2))),
						new Section(2, "End", SectionType.END, List.of())));
		repository.save(uploaded);

		assertThat(repository().findById(uploaded.id())).contains(uploaded);
	}
}
