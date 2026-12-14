package com.adventure.adapter.out.persistence.json;

import java.util.List;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * JSON shape of a book file. Kept separate from the domain so file quirks
 * (ids as numbers or strings, unknown fields) never leak into the model.
 * Numeric fields rely on Jackson coercing strings such as {@code "500"} to int.
 * <p>
 * {@code description}, {@code category} and {@code tags} are optional: the provided books
 * do not have them (their metadata comes from {@link BookMetadataDocument}).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record BookDocument(String title, String author, String difficulty, List<SectionDocument> sections,
		String description, String category, List<String> tags) {

	/** Metadata a book file may carry itself. */
	public BookMetadataDocument metadata() {
		return new BookMetadataDocument(description, category, tags);
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record SectionDocument(int id, String text, String type, List<OptionDocument> options) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record OptionDocument(String description, int gotoId, ConsequenceDocument consequence) {
	}

	@JsonIgnoreProperties(ignoreUnknown = true)
	public record ConsequenceDocument(String type, int value, String text) {
	}
}
