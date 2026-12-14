package com.adventure.adapter.out.persistence.s3;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Repository;

import com.adventure.adapter.out.persistence.BookLoader;
import com.adventure.adapter.out.persistence.json.BookDocumentMapper;
import com.adventure.adapter.out.persistence.json.BookMetadataDocument;
import com.adventure.adapter.out.persistence.json.JsonBookReader;
import com.adventure.application.port.out.BookRepository;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Exception;
import software.amazon.awssdk.services.s3.model.S3Object;
import tools.jackson.databind.ObjectMapper;

/**
 * Books stored in an S3 bucket (RustFS when running with Docker), served from memory.
 * <p>
 * At startup it waits for the object store, creates the bucket when missing and, when
 * the bucket holds no book yet, copies the provided books into it <em>exactly as they
 * are</em> (the empty and invalid ones included). From then on the bucket is the source
 * of truth: uploaded books are written to it and are never overwritten by a later seed.
 * <p>
 * Books are read with the same {@link JsonBookReader} as in file storage, so the same
 * rules apply (ids as numbers or strings, broken files skipped...), and the metadata
 * file is applied the same way.
 */
@Repository
@ConditionalOnProperty(name = "adventure.books.storage", havingValue = "s3")
public class S3BookRepository implements BookRepository {

	private static final Logger log = LoggerFactory.getLogger(S3BookRepository.class);

	private static final Duration RETRY_DELAY = Duration.ofSeconds(2);

	private final S3Client s3;
	private final ObjectMapper mapper;
	private final S3BookStorageProperties properties;
	private final Map<BookId, Book> books = new ConcurrentHashMap<>();

	public S3BookRepository(S3Client s3, ObjectMapper mapper, S3BookStorageProperties properties,
			ResourcePatternResolver resolver,
			@Value("${adventure.books.location}") String providedBooks,
			@Value("${adventure.books.metadata:}") String metadataLocation) {
		this.s3 = Objects.requireNonNull(s3, "s3");
		this.mapper = Objects.requireNonNull(mapper, "mapper");
		this.properties = Objects.requireNonNull(properties, "properties");

		waitForStorage();
		createBucketIfMissing();
		if (properties.seed() && listBookKeys().isEmpty()) {
			seed(resources(resolver, providedBooks));
		}

		JsonBookReader reader = new JsonBookReader(mapper);
		Map<String, BookMetadataDocument> metadata = metadataLocation.isBlank() ? Map.of()
				: reader.readMetadata(resolver.getResource(metadataLocation));
		List<Resource> files = listBookKeys().stream().map(this::download).toList();
		books.putAll(BookLoader.load(reader, files, metadata));
		log.info("Loaded {} book(s) from s3://{}/{}: {}", books.size(), properties.bucket(), properties.prefix(),
				books.keySet());
	}

	@Override
	public List<Book> findAll() {
		return List.copyOf(books.values());
	}

	@Override
	public Optional<Book> findById(BookId bookId) {
		return Optional.ofNullable(books.get(bookId));
	}

	/** Writes the book to the bucket, then makes it available. */
	@Override
	public void save(Book book) {
		byte[] content = mapper.writeValueAsBytes(BookDocumentMapper.toDocument(book));
		put(keyOf(book.id().value() + ".json"), content);
		books.put(book.id(), book);
	}

	/**
	 * In Docker the object store may start after the application: retry until it
	 * answers or {@code startup-timeout} is over.
	 */
	private void waitForStorage() {
		Instant deadline = Instant.now().plus(properties.startupTimeout());
		while (true) {
			try {
				s3.listBuckets();
				return;
			} catch (SdkClientException e) {
				if (Instant.now().isAfter(deadline)) {
					throw new IllegalStateException("Object store not reachable at " + properties.endpoint()
							+ " after " + properties.startupTimeout(), e);
				}
				log.info("Waiting for the object store at {}...", properties.endpoint());
				sleep();
			}
		}
	}

	private void createBucketIfMissing() {
		try {
			s3.headBucket(HeadBucketRequest.builder().bucket(properties.bucket()).build());
		} catch (NoSuchBucketException e) {
			s3.createBucket(CreateBucketRequest.builder().bucket(properties.bucket()).build());
			log.info("Created bucket '{}'", properties.bucket());
		} catch (S3Exception e) {
			if (e.statusCode() != 404) {
				throw e;
			}
			s3.createBucket(CreateBucketRequest.builder().bucket(properties.bucket()).build());
			log.info("Created bucket '{}'", properties.bucket());
		}
	}

	/** Copies the provided book files byte for byte. */
	private void seed(List<Resource> providedBooks) {
		for (Resource book : providedBooks) {
			String fileName = Objects.requireNonNullElse(book.getFilename(), book.getDescription());
			try {
				put(keyOf(fileName), book.getContentAsByteArray());
			} catch (IOException e) {
				throw new UncheckedIOException("Cannot read provided book " + fileName, e);
			}
		}
		log.info("Seeded bucket '{}' with {} provided book file(s)", properties.bucket(), providedBooks.size());
	}

	/** Keys of the book files ({@code <prefix>*.json}), sorted for a stable load order. */
	private List<String> listBookKeys() {
		List<String> keys = new ArrayList<>();
		String token = null;
		do {
			ListObjectsV2Response page = s3.listObjectsV2(ListObjectsV2Request.builder()
					.bucket(properties.bucket())
					.prefix(properties.prefix())
					.continuationToken(token)
					.build());
			page.contents().stream()
					.map(S3Object::key)
					.filter(key -> key.endsWith(".json"))
					.forEach(keys::add);
			token = Boolean.TRUE.equals(page.isTruncated()) ? page.nextContinuationToken() : null;
		} while (token != null);
		keys.sort(Comparator.naturalOrder());
		return keys;
	}

	/** Downloads a book file as a resource named after it, as the reader derives the id from the name. */
	private Resource download(String key) {
		byte[] content = s3.getObjectAsBytes(GetObjectRequest.builder()
				.bucket(properties.bucket()).key(key).build()).asByteArray();
		String fileName = key.substring(key.lastIndexOf('/') + 1);
		return new ByteArrayResource(content, "s3://" + properties.bucket() + "/" + key) {
			@Override
			public String getFilename() {
				return fileName;
			}
		};
	}

	private void put(String key, byte[] content) {
		s3.putObject(PutObjectRequest.builder()
				.bucket(properties.bucket())
				.key(key)
				.contentType("application/json")
				.build(), RequestBody.fromBytes(content));
	}

	private String keyOf(String fileName) {
		return properties.prefix() + fileName;
	}

	private static List<Resource> resources(ResourcePatternResolver resolver, String location) {
		try {
			return Arrays.asList(resolver.getResources(location));
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot list provided books at " + location, e);
		}
	}

	private static void sleep() {
		try {
			Thread.sleep(RETRY_DELAY);
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
			throw new IllegalStateException("Interrupted while waiting for the object store", e);
		}
	}
}
