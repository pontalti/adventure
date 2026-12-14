package com.adventure.adapter.in.rest;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.util.UriComponentsBuilder;

import com.adventure.adapter.in.rest.dto.BookResponse;
import com.adventure.application.port.in.AddBookUseCase;
import com.adventure.application.port.in.BookQuery;
import com.adventure.application.port.in.GetBookUseCase;
import com.adventure.application.port.in.ListBooksUseCase;
import com.adventure.application.port.in.NewBook;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.BookMetadata;
import com.adventure.domain.book.Difficulty;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/books")
@Tag(name = "Books", description = "Adventure library")
public class BookController {

	private final ListBooksUseCase listBooks;
	private final GetBookUseCase getBook;
	private final AddBookUseCase addBook;

	public BookController(ListBooksUseCase listBooks, GetBookUseCase getBook, AddBookUseCase addBook) {
		this.listBooks = listBooks;
		this.getBook = getBook;
		this.addBook = addBook;
	}

	@GetMapping
	@Operation(summary = "List books, optionally filtered by text (title, author, category, tags), "
			+ "difficulty and category")
	public List<BookResponse> list(@RequestParam(required = false) String search,
			@RequestParam(required = false) Difficulty difficulty,
			@RequestParam(required = false) String category) {
		return listBooks.listBooks(new BookQuery(search, difficulty, category)).stream()
				.map(BookResponse::from)
				.toList();
	}

	@GetMapping("/{bookId}")
	@Operation(summary = "Get a book, including its validation result")
	public BookResponse get(@PathVariable String bookId) {
		return BookResponse.from(getBook.getBook(new BookId(bookId)));
	}

	/**
	 * Adds a book from a file in the same format as the provided ones. The id comes from
	 * the file name. A book breaking the structural rules is added and reported as not
	 * playable; a file that is not a book is refused (400), as is an existing id (409).
	 *
	 * @param tags comma-separated, or the parameter repeated
	 */
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	@Operation(summary = "Add a book from a JSON file, with optional description, category and tags")
	public ResponseEntity<BookResponse> add(@RequestPart("file") MultipartFile file,
			@RequestParam(required = false) String description,
			@RequestParam(required = false) String category,
			@RequestParam(required = false) List<String> tags,
			UriComponentsBuilder uriBuilder) {
		String fileName = file.getOriginalFilename() == null ? file.getName() : file.getOriginalFilename();
		BookResponse book = BookResponse.from(addBook.addBook(
				new NewBook(fileName, bytesOf(file), new BookMetadata(description, category, tags))));
		var location = uriBuilder.path("/api/books/{bookId}").buildAndExpand(book.id()).toUri();
		return ResponseEntity.created(location).body(book);
	}

	private static byte[] bytesOf(MultipartFile file) {
		try {
			return file.getBytes();
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot read the uploaded file", e);
		}
	}
}
