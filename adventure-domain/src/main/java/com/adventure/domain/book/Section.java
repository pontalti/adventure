package com.adventure.domain.book;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * A numbered part of the book: a text followed by the options the reader can choose.
 */
public record Section(int id, String text, SectionType type, List<Option> options) {

	public Section {
		Objects.requireNonNull(text, "text");
		Objects.requireNonNull(type, "type");
		options = options == null ? List.of() : List.copyOf(options);
	}

	public boolean isBeginning() {
		return type == SectionType.BEGIN;
	}

	public boolean isEnding() {
		return type == SectionType.END;
	}

	/**
	 * @param index zero-based position of the option
	 */
	public Optional<Option> option(int index) {
		if (index < 0 || index >= options.size()) {
			return Optional.empty();
		}
		return Optional.of(options.get(index));
	}
}
