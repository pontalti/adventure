package com.adventure.domain.book;

import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Estimates how long it takes to read a whole book: every section and every choice,
 * plus a short pause for each decision. It is an upper bound for one playthrough,
 * which follows a single path; it gives readers an idea of the book's size and works
 * for any book, including uploaded ones.
 */
public final class ReadingTime {

	/** Average adult silent reading speed. */
	static final int WORDS_PER_MINUTE = 200;

	/** Time to weigh the options of a section. */
	static final double MINUTES_PER_DECISION = 0.25;

	private static final Pattern WHITESPACE = Pattern.compile("\\s+");

	private ReadingTime() {
	}

	/**
	 * @return estimated minutes, at least 1
	 */
	public static int estimatedMinutes(Book book) {
		long words = book.sections().stream()
				.flatMap(section -> Stream.concat(Stream.of(section.text()),
						section.options().stream().map(Option::description)))
				.mapToLong(ReadingTime::countWords)
				.sum();
		long decisions = book.sections().stream().filter(section -> !section.options().isEmpty()).count();
		double minutes = (double) words / WORDS_PER_MINUTE + decisions * MINUTES_PER_DECISION;
		return (int) Math.max(1, Math.ceil(minutes));
	}

	private static long countWords(String text) {
		String trimmed = text.strip();
		return trimmed.isEmpty() ? 0 : WHITESPACE.split(trimmed).length;
	}
}
