package com.adventure.adapter.in.rest;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;

import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.application.port.out.BookParser;
import com.adventure.application.port.out.BookRepository;
import com.adventure.application.port.out.GameRepository;
import com.adventure.application.service.AddBookService;
import com.adventure.application.service.BookCatalogService;
import com.adventure.application.service.GameService;
import com.adventure.domain.book.Book;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookMetadata;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.book.Difficulty;
import com.adventure.domain.book.Option;
import com.adventure.domain.book.Section;
import com.adventure.domain.book.SectionType;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;

/**
 * Real application services over in-memory test books: the slice tests exercise the
 * whole request → use case → response path without mocks.
 */
@TestConfiguration(proxyBeanMethods = false)
public class RestTestConfiguration {

	/** Valid. 1 → 20 (lose 4) → 100 (END), or 1 → 200 (END). */
	static Book crystalCaverns() {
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
						List.of("Magic", "Crystals")));
	}

	/** Invalid: points to a missing section and has no ending. */
	static Book piratesOfTheJadeSea() {
		return new Book(new BookId("pirates-jade-sea"), "Pirates of the Jade Sea", "Marina Blackwood",
				Difficulty.MEDIUM,
				List.of(new Section(1, "Ship", SectionType.BEGIN, List.of(Option.to("Interrogate", 999)))));
	}

	@Bean
	BookRepository bookRepository() {
		Map<BookId, Book> books = List.of(crystalCaverns(), piratesOfTheJadeSea()).stream()
				.collect(Collectors.toMap(Book::id, Function.identity()));
		return new BookRepository() {
			@Override
			public List<Book> findAll() {
				return List.copyOf(books.values());
			}

			@Override
			public Optional<Book> findById(BookId bookId) {
				return Optional.ofNullable(books.get(bookId));
			}

			@Override
			public void save(Book book) {
				books.put(book.id(), book);
			}
		};
	}

	/** Refuses "not a book"; anything else becomes a copy of the crystal caverns with the given id. */
	@Bean
	BookParser bookParser() {
		return (bookId, content) -> {
			if (new String(content, StandardCharsets.UTF_8).equals("not a book")) {
				throw new InvalidBookFileException("The file is not valid JSON");
			}
			Book template = crystalCaverns();
			return new Book(bookId, "Uploaded Quest", template.author(), template.difficulty(), template.sections());
		};
	}

	@Bean
	AddBookService addBookService(BookRepository bookRepository, BookParser bookParser) {
		return new AddBookService(bookRepository, bookParser);
	}

	@Bean
	GameRepository gameRepository() {
		Map<GameId, GameSession> games = new ConcurrentHashMap<>();
		return new GameRepository() {
			@Override
			public void save(GameSession game) {
				games.put(game.id(), game);
			}

			@Override
			public Optional<GameSession> findById(GameId gameId) {
				return Optional.ofNullable(games.get(gameId));
			}
		};
	}

	@Bean
	BookCatalogService bookCatalogService(BookRepository bookRepository) {
		return new BookCatalogService(bookRepository);
	}

	@Bean
	GameService gameService(BookRepository bookRepository, GameRepository gameRepository) {
		return new GameService(bookRepository, gameRepository);
	}
}
