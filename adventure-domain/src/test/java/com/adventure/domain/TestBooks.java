package com.adventure.domain;

import java.util.List;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;

/**
 * Test fixtures.
 */
public final class TestBooks {

	public static final BookId BOOK_ID = new BookId("test-book");

	private TestBooks() {
	}

	public static Book book(Section... sections) {
		return new Book(BOOK_ID, "Test Book", "Tester", Difficulty.EASY, List.of(sections));
	}

	public static Section begin(int id, Option... options) {
		return new Section(id, "Begin " + id, SectionType.BEGIN, List.of(options));
	}

	public static Section node(int id, Option... options) {
		return new Section(id, "Node " + id, SectionType.NODE, List.of(options));
	}

	public static Section end(int id) {
		return new Section(id, "End " + id, SectionType.END, List.of());
	}

	public static Option go(int gotoId) {
		return Option.to("Go to " + gotoId, gotoId);
	}

	public static Option lose(int gotoId, int points) {
		return new Option("Risky way to " + gotoId, gotoId,
				new Consequence(ConsequenceType.LOSE_HEALTH, points, "Ouch"));
	}

	public static Option gain(int gotoId, int points) {
		return new Option("Rest before " + gotoId, gotoId,
				new Consequence(ConsequenceType.GAIN_HEALTH, points, "You feel better"));
	}

	/**
	 * Valid book:
	 * 1 (BEGIN) → 20 (lose 4) → 30 → 100 (END)
	 * 1 (BEGIN) → 200 (END)
	 * 20 → 300 (gain 3) → 100 (END)
	 */
	public static Book validBook() {
		return book(
				begin(1, lose(20, 4), go(200)),
				node(20, go(30), gain(300, 3)),
				node(30, go(100)),
				node(300, go(100)),
				end(100),
				end(200));
	}
}
