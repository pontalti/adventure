package com.adventure.adapter.out.persistence;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;

import com.adventure.adapter.out.persistence.json.BookMetadataDocument;
import com.adventure.adapter.out.persistence.json.JsonBookReader;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;

/**
 * Builds the catalog from book files, wherever they are stored: reads each file
 * (broken ones are skipped by the reader), adds the metadata of the metadata file,
 * and keeps the first book of each id.
 */
public final class BookLoader {

	private static final Logger log = LoggerFactory.getLogger(BookLoader.class);

	private BookLoader() {
	}

	/**
	 * @param files    book files, in priority order: on duplicate ids the first one wins
	 * @param metadata book id → metadata, from the metadata file
	 * @return books by id, in file order
	 */
	public static Map<BookId, Book> load(JsonBookReader reader, List<Resource> files,
			Map<String, BookMetadataDocument> metadata) {
		Map<BookId, Book> loaded = new LinkedHashMap<>();
		for (Resource file : files) {
			reader.read(file)
					.map(book -> withMetadata(book, metadata))
					.ifPresent(book -> {
						if (loaded.putIfAbsent(book.id(), book) != null) {
							log.warn("Skipping duplicate book id '{}' ({})", book.id(), file.getDescription());
						}
					});
		}
		metadata.keySet().stream()
				.filter(id -> !loaded.containsKey(new BookId(id)))
				.forEach(id -> log.warn("Metadata for unknown book '{}' is ignored", id));
		return loaded;
	}

	private static Book withMetadata(Book book, Map<String, BookMetadataDocument> metadata) {
		BookMetadataDocument document = metadata.get(book.id().value());
		return document == null ? book : book.withMetadata(document.toDomain());
	}
}
