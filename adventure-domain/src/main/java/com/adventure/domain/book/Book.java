package com.adventure.domain.book;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * An adventure book. A book is always loadable, even when it breaks the structural
 * rules: use {@link #validate()} to know whether it can be played.
 *
 * @param metadata presentation data (blurb, genre, keywords); {@link BookMetadata#EMPTY} when unknown
 */
public record Book(BookId id, String title, String author, Difficulty difficulty, List<Section> sections,
		BookMetadata metadata) {

	public Book {
		Objects.requireNonNull(id, "id");
		Objects.requireNonNull(title, "title");
		Objects.requireNonNull(author, "author");
		Objects.requireNonNull(difficulty, "difficulty");
		sections = sections == null ? List.of() : List.copyOf(sections);
		metadata = metadata == null ? BookMetadata.EMPTY : metadata;
	}

	/** A book without metadata. */
	public Book(BookId id, String title, String author, Difficulty difficulty, List<Section> sections) {
		this(id, title, author, difficulty, sections, BookMetadata.EMPTY);
	}

	public Book withMetadata(BookMetadata metadata) {
		return new Book(id, title, author, difficulty, sections, metadata);
	}

	public Optional<Section> section(int sectionId) {
		return sections.stream().filter(section -> section.id() == sectionId).findFirst();
	}

	public Optional<Section> beginning() {
		return sections.stream().filter(Section::isBeginning).findFirst();
	}

	public List<BookViolation> validate() {
		return BookValidator.validate(this);
	}

	public boolean isValid() {
		return validate().isEmpty();
	}

	/** @see ReadingTime */
	public int estimatedMinutes() {
		return ReadingTime.estimatedMinutes(this);
	}
}
