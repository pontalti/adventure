package com.adventure.application.support;

import java.util.List;

import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookMetadata;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;

public final class Books {

	private Books() {
	}

	/** Valid. 1 → 20 (lose 4) → 100 (END), or 1 → 200 (END). */
	public static Book crystalCaverns() {
		return new Book(new BookId("crystal-caverns"), "The Crystal Caverns", "Evelyn Stormrider", Difficulty.EASY,
				List.of(
						new Section(1, "Entrance", SectionType.BEGIN, List.of(
								new Option("Cross the bridge", 20,
										new Consequence(ConsequenceType.LOSE_HEALTH, 4, "The rope burns your hands")),
								Option.to("Go back home", 200))),
						new Section(20, "Deep cave", SectionType.NODE, List.of(Option.to("Take the crystal", 100))),
						new Section(100, "Treasure", SectionType.END, List.of()),
						new Section(200, "Home", SectionType.END, List.of())))
				.withMetadata(new BookMetadata("Deep beneath the mountains.", "Fantasy",
						List.of("Magic", "Underground", "Crystals")));
	}

	/** Invalid: points to a missing section and has no ending. */
	public static Book piratesOfTheJadeSea() {
		return new Book(new BookId("pirates-jade-sea"), "Pirates of the Jade Sea", "Marina Blackwood",
				Difficulty.MEDIUM,
				List.of(new Section(1, "Ship", SectionType.BEGIN, List.of(Option.to("Interrogate", 999)))));
	}

	/** Valid, hard. */
	public static Book thePrisoner() {
		return new Book(new BookId("the-prisoner"), "The Prisoner", "Daniel El Fuego", Difficulty.HARD,
				List.of(
						new Section(1, "Cell", SectionType.BEGIN, List.of(Option.to("Open the door", 1000))),
						new Section(1000, "Free", SectionType.END, List.of())))
				.withMetadata(new BookMetadata("Escape the cell.", "Mystery", List.of("Escape", "Puzzle")));
	}
}
