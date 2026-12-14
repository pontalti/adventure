package com.adventure.adapter.out.persistence.json;

import java.io.IOException;
import java.io.InputStream;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/**
 * Reads one book file. A broken file (empty, malformed JSON, missing fields) is logged
 * and skipped so it never prevents the application from starting.
 * <p>
 * Structurally invalid books (e.g. missing beginning) are NOT skipped: they load
 * normally and are reported by the domain validation.
 */
public final class JsonBookReader {

	private static final Logger log = LoggerFactory.getLogger(JsonBookReader.class);

	private static final TypeReference<Map<String, BookMetadataDocument>> METADATA_TYPE = new TypeReference<>() {
	};

	private final ObjectMapper mapper;

	public JsonBookReader(ObjectMapper mapper) {
		this.mapper = Objects.requireNonNull(mapper, "mapper");
	}

	public Optional<Book> read(Resource resource) {
		String fileName = Objects.requireNonNullElse(resource.getFilename(), resource.getDescription());
		try (InputStream input = resource.getInputStream()) {
			BookDocument document = mapper.readValue(input, BookDocument.class);
			if (document == null) {
				log.warn("Skipping book file '{}': file is empty", fileName);
				return Optional.empty();
			}
			return Optional.of(BookDocumentMapper.toDomain(bookIdOf(fileName), document));
		} catch (JacksonException e) {
			log.warn("Skipping book file '{}': invalid JSON ({})", fileName, e.getOriginalMessage());
			return Optional.empty();
		} catch (IOException | IllegalArgumentException | NullPointerException e) {
			log.warn("Skipping book file '{}': {}", fileName, e.getMessage());
			return Optional.empty();
		}
	}

	/**
	 * Reads the metadata file (book id → metadata). A missing or broken file only
	 * means no metadata: it is logged and never prevents the application from starting.
	 */
	public Map<String, BookMetadataDocument> readMetadata(Resource resource) {
		if (!resource.exists()) {
			log.warn("No book metadata: '{}' not found", resource.getDescription());
			return Map.of();
		}
		try (InputStream input = resource.getInputStream()) {
			Map<String, BookMetadataDocument> metadata = mapper.readValue(input, METADATA_TYPE);
			if (metadata == null) {
				return Map.of();
			}
			// Map.copyOf rejects null values ("id": null)
			metadata.values().removeIf(Objects::isNull);
			return Map.copyOf(metadata);
		} catch (IOException | JacksonException e) {
			log.warn("Ignoring book metadata '{}': {}", resource.getDescription(), e.getMessage());
			return Map.of();
		}
	}

	/** {@code "The-Prisoner.json"} → {@code "the-prisoner"}, see {@link BookId#fromFileName}. */
	static BookId bookIdOf(String fileName) {
		return BookId.fromFileName(fileName);
	}
}
