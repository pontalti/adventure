package com.adventure.adapter.in.rest.dto;

import java.util.List;

import com.adventure.application.port.in.BookOverview;

/**
 * @param category         {@code null} when unknown
 * @param sectionCount     number of sections ("chapters")
 * @param estimatedMinutes time to read the whole book
 */
public record BookResponse(String id, String title, String author, String difficulty, String description,
		String category, List<String> tags, int sectionCount, int estimatedMinutes, boolean playable,
		List<ViolationResponse> violations) {

	public static BookResponse from(BookOverview book) {
		return new BookResponse(book.id().value(), book.title(), book.author(), book.difficulty().name(),
				book.description(), book.category(), book.tags(), book.sectionCount(), book.estimatedMinutes(),
				book.playable(), ViolationResponse.from(book.violations()));
	}
}
