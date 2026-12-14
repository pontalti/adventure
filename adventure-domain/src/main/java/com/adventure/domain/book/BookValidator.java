package com.adventure.domain.book;

import static java.util.stream.Collectors.counting;
import static java.util.stream.Collectors.groupingBy;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.adventure.domain.book.BookViolation.Rule;

/**
 * Checks the structural rules of a book. A book is invalid when:
 * <ul>
 * <li>it has no beginning, or more than one;</li>
 * <li>it has no ending (several are allowed);</li>
 * <li>an option points to a section that does not exist;</li>
 * <li>a non-ending section has no options;</li>
 * <li>two sections share the same id (makes navigation ambiguous).</li>
 * </ul>
 * All violations are collected, so the caller can report every problem at once.
 */
public final class BookValidator {

	private BookValidator() {
	}

	public static List<BookViolation> validate(Book book) {
		List<BookViolation> violations = new ArrayList<>();
		List<Section> sections = book.sections();

		checkBeginning(sections, violations);
		checkEnding(sections, violations);
		checkDuplicateIds(sections, violations);
		checkNextSections(sections, violations);
		checkOptionsOfNonEndingSections(sections, violations);

		return List.copyOf(violations);
	}

	private static void checkBeginning(List<Section> sections, List<BookViolation> violations) {
		List<Integer> beginnings = sections.stream().filter(Section::isBeginning).map(Section::id).toList();
		if (beginnings.isEmpty()) {
			violations.add(new BookViolation(Rule.NO_BEGINNING, "Book has no beginning section"));
		} else if (beginnings.size() > 1) {
			violations.add(new BookViolation(Rule.MULTIPLE_BEGINNINGS,
					"Book has more than one beginning section: " + beginnings));
		}
	}

	private static void checkEnding(List<Section> sections, List<BookViolation> violations) {
		if (sections.stream().noneMatch(Section::isEnding)) {
			violations.add(new BookViolation(Rule.NO_ENDING, "Book has no ending section"));
		}
	}

	private static void checkDuplicateIds(List<Section> sections, List<BookViolation> violations) {
		sections.stream()
				.collect(groupingBy(Section::id, counting()))
				.entrySet().stream()
				.filter(entry -> entry.getValue() > 1)
				.map(entry -> new BookViolation(Rule.DUPLICATE_SECTION_ID,
						"Section id " + entry.getKey() + " is used " + entry.getValue() + " times"))
				.forEach(violations::add);
	}

	private static void checkNextSections(List<Section> sections, List<BookViolation> violations) {
		Set<Integer> existingIds = sections.stream().map(Section::id).collect(Collectors.toSet());
		for (Section section : sections) {
			List<Option> options = section.options();
			for (int i = 0; i < options.size(); i++) {
				int gotoId = options.get(i).gotoId();
				if (!existingIds.contains(gotoId)) {
					violations.add(new BookViolation(Rule.INVALID_NEXT_SECTION,
							"Section " + section.id() + ", option " + (i + 1)
									+ " points to missing section " + gotoId));
				}
			}
		}
	}

	private static void checkOptionsOfNonEndingSections(List<Section> sections, List<BookViolation> violations) {
		sections.stream()
				.filter(section -> !section.isEnding() && section.options().isEmpty())
				.map(section -> new BookViolation(Rule.NON_ENDING_SECTION_WITHOUT_OPTIONS,
						"Section " + section.id() + " is not an ending but has no options"))
				.forEach(violations::add);
	}
}
