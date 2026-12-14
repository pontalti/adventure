package com.adventure.adapter.out.persistence.json;

import java.util.List;
import java.util.Locale;

import com.adventure.adapter.out.persistence.json.BookDocument.ConsequenceDocument;
import com.adventure.adapter.out.persistence.json.BookDocument.OptionDocument;
import com.adventure.adapter.out.persistence.json.BookDocument.SectionDocument;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;

/**
 * Converts between the JSON documents and the domain objects.
 *
 * @throws IllegalArgumentException (from {@link #toDomain}) when a required field is missing
 *                                  or an enum value is unknown
 */
public final class BookDocumentMapper {

	private BookDocumentMapper() {
	}

	public static Book toDomain(BookId id, BookDocument document) {
		List<Section> sections = document.sections() == null ? List.of()
				: document.sections().stream().map(BookDocumentMapper::toSection).toList();
		return new Book(id,
				required(document.title(), "title"),
				required(document.author(), "author"),
				parse(Difficulty.class, document.difficulty(), "difficulty"),
				sections,
				document.metadata().toDomain());
	}

	/** Inverse of {@link #toDomain}: used to store uploaded books in the same format. */
	public static BookDocument toDocument(Book book) {
		var metadata = book.metadata();
		return new BookDocument(book.title(), book.author(), book.difficulty().name(),
				book.sections().stream().map(BookDocumentMapper::toDocument).toList(),
				metadata.description().isEmpty() ? null : metadata.description(), metadata.category(),
				metadata.tags().isEmpty() ? null : metadata.tags());
	}

	private static SectionDocument toDocument(Section section) {
		return new SectionDocument(section.id(), section.text(), section.type().name(),
				section.options().stream()
						.map(option -> new OptionDocument(option.description(), option.gotoId(),
								option.findConsequence()
										.map(c -> new ConsequenceDocument(c.type().name(), c.value(), c.text()))
										.orElse(null)))
						.toList());
	}

	private static Section toSection(SectionDocument section) {
		List<Option> options = section.options() == null ? List.of()
				: section.options().stream().map(BookDocumentMapper::toOption).toList();
		return new Section(section.id(),
				required(section.text(), "section " + section.id() + " text"),
				parse(SectionType.class, section.type(), "section " + section.id() + " type"),
				options);
	}

	private static Option toOption(OptionDocument option) {
		return new Option(required(option.description(), "option description"), option.gotoId(),
				option.consequence() == null ? null : toConsequence(option.consequence()));
	}

	private static Consequence toConsequence(ConsequenceDocument consequence) {
		return new Consequence(parse(ConsequenceType.class, consequence.type(), "consequence type"),
				consequence.value(), consequence.text());
	}

	private static String required(String value, String field) {
		if (value == null || value.isBlank()) {
			throw new IllegalArgumentException("Missing " + field);
		}
		return value;
	}

	private static <E extends Enum<E>> E parse(Class<E> type, String value, String field) {
		try {
			return Enum.valueOf(type, required(value, field).strip().toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			throw new IllegalArgumentException("Invalid " + field + ": '" + value + "'", e);
		}
	}
}
