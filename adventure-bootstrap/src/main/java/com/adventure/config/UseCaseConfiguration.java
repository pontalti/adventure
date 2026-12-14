package com.adventure.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.adventure.application.port.out.BookParser;
import com.adventure.application.port.out.BookRepository;
import com.adventure.application.port.out.GameRepository;
import com.adventure.application.service.AddBookService;
import com.adventure.application.service.BookCatalogService;
import com.adventure.application.service.GameService;

/**
 * Registers the framework-free application services as Spring beans. Adapters depend on
 * the use case interfaces (ports in), never on these classes.
 */
@Configuration(proxyBeanMethods = false)
public class UseCaseConfiguration {

	@Bean
	BookCatalogService bookCatalogService(BookRepository bookRepository) {
		return new BookCatalogService(bookRepository);
	}

	@Bean
	GameService gameService(BookRepository bookRepository, GameRepository gameRepository) {
		return new GameService(bookRepository, gameRepository);
	}

	@Bean
	AddBookService addBookService(BookRepository bookRepository, BookParser bookParser) {
		return new AddBookService(bookRepository, bookParser);
	}
}
