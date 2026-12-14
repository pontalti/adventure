package com.adventure.domain.book;

import java.util.List;
import java.util.Optional;

/**
 * Presentation data of a book that cannot be derived from its sections:
 * a blurb, a genre and keywords. All optional.
 *
 * @param description short blurb, empty when unknown
 * @param category    genre (e.g. "Fantasy"), {@code null} when unknown
 * @param tags        keywords, possibly empty
 */
public record BookMetadata(String description, String category, List<String> tags) {

	public static final BookMetadata EMPTY = new BookMetadata("", null, List.of());

	public BookMetadata {
		description = description == null ? "" : description.strip();
		category = category == null || category.isBlank() ? null : category.strip();
		tags = tags == null ? List.of()
				: tags.stream().filter(tag -> tag != null && !tag.isBlank()).map(String::strip).distinct().toList();
	}

	/** Field by field, keeps this metadata's values and falls back on {@code other}'s missing ones. */
	public BookMetadata orElse(BookMetadata other) {
		return new BookMetadata(description.isEmpty() ? other.description() : description,
				category == null ? other.category() : category,
				tags.isEmpty() ? other.tags() : tags);
	}

	public Optional<String> findCategory() {
		return Optional.ofNullable(category);
	}
}
