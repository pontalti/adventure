package com.adventure.adapter.out.persistence;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.ResourcePatternResolver;
import org.springframework.stereotype.Repository;

import com.adventure.adapter.out.persistence.json.BookDocumentMapper;
import com.adventure.adapter.out.persistence.json.BookMetadataDocument;
import com.adventure.adapter.out.persistence.json.JsonBookReader;
import com.adventure.application.port.out.BookRepository;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

import tools.jackson.databind.ObjectMapper;

/**
 * Books stored as JSON files, served from memory.
 * <ul>
 * <li>Provided books: every file matching {@code adventure.books.location}, read at startup.</li>
 * <li>Uploaded books: written to {@code adventure.books.upload-directory} (one file per book,
 * same format) and read back at startup, so they survive a restart.</li>
 * </ul>
 * Metadata (description, category, tags) comes from {@code adventure.books.metadata},
 * a separate file mapping book ids to metadata, so the book files stay exactly as
 * provided. It takes precedence over metadata a book file may carry itself.
 * <p>
 * Default storage ({@code adventure.books.storage=file}); {@code s3} switches to
 * {@link com.adventure.adapter.out.persistence.s3.S3BookRepository}.
 */
@Repository
@ConditionalOnProperty(name = "adventure.books.storage", havingValue = "file", matchIfMissing = true)
public class JsonBookRepository implements BookRepository {

	private static final Logger log = LoggerFactory.getLogger(JsonBookRepository.class);

	private final ObjectMapper mapper;
	private final Path uploadDirectory;
	private final Map<BookId, Book> books = new ConcurrentHashMap<>();

	public JsonBookRepository(ResourcePatternResolver resolver, ObjectMapper mapper,
			@Value("${adventure.books.location}") String location,
			@Value("${adventure.books.metadata:}") String metadataLocation,
			@Value("${adventure.books.upload-directory:data/books}") String uploadDirectory) {
		this.mapper = mapper;
		this.uploadDirectory = Path.of(uploadDirectory).toAbsolutePath().normalize();

		JsonBookReader reader = new JsonBookReader(mapper);
		Map<String, BookMetadataDocument> metadata = metadataLocation.isBlank() ? Map.of()
				: reader.readMetadata(resolver.getResource(metadataLocation));

		List<Resource> files = new ArrayList<>(List.of(resources(resolver, location)));
		files.addAll(uploadedFiles());

		Map<BookId, Book> loaded = BookLoader.load(reader, files, metadata);
		books.putAll(loaded);
		log.info("Loaded {} book(s) from '{}' and '{}': {}", books.size(), location, this.uploadDirectory,
				loaded.keySet());
	}

	private static Resource[] resources(ResourcePatternResolver resolver, String location) {
		try {
			return resolver.getResources(location);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot list book files at " + location, e);
		}
	}

	private List<Resource> uploadedFiles() {
		if (!Files.isDirectory(uploadDirectory)) {
			return List.of();
		}
		List<Resource> files = new ArrayList<>();
		try (DirectoryStream<Path> stream = Files.newDirectoryStream(uploadDirectory, "*.json")) {
			stream.forEach(path -> files.add(new FileSystemResource(path)));
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot list uploaded books in " + uploadDirectory, e);
		}
		files.sort((a, b) -> a.getDescription().compareTo(b.getDescription()));
		return files;
	}

	@Override
	public List<Book> findAll() {
		return List.copyOf(books.values());
	}

	@Override
	public Optional<Book> findById(BookId bookId) {
		return Optional.ofNullable(books.get(bookId));
	}

	/**
	 * Writes the book to the upload directory (temporary file, then moved in place),
	 * then makes it available. The id is a slug, so it is a safe file name.
	 */
	@Override
	public void save(Book book) {
		try {
			Files.createDirectories(uploadDirectory);
			Path temporary = Files.createTempFile(uploadDirectory, "upload-", ".tmp");
			mapper.writeValue(temporary.toFile(), BookDocumentMapper.toDocument(book));
			Files.move(temporary, uploadDirectory.resolve(book.id().value() + ".json"), REPLACE_EXISTING,
					ATOMIC_MOVE);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot save book " + book.id(), e);
		}
		books.put(book.id(), book);
	}
}
