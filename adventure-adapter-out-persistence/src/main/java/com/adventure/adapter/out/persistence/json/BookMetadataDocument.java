package com.adventure.adapter.out.persistence.json;

import java.util.List;

import com.adventure.domain.book.BookMetadata;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * JSON shape of a book's metadata, either inside a book file or in the separate
 * metadata file ({@code book-metadata.json}: book id → metadata).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookMetadataDocument(String description, String category, List<String> tags) {

	public boolean isEmpty() {
		return toDomain().equals(BookMetadata.EMPTY);
	}

	public BookMetadata toDomain() {
		return new BookMetadata(description, category, tags);
	}
}
