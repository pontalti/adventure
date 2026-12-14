package com.adventure.adapter.in.rest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookController.class)
@Import(RestTestConfiguration.class)
// Uploads change the in-memory books: give the other test classes a fresh context
@DirtiesContext
class BookUploadControllerTest {

	@Autowired
	private MockMvc mvc;

	private static MockMultipartFile file(String name, String content) {
		return new MockMultipartFile("file", name, MediaType.APPLICATION_JSON_VALUE,
				content.getBytes(StandardCharsets.UTF_8));
	}

	@Test
	void adds_a_book_with_the_form_metadata() throws Exception {
		mvc.perform(multipart("/api/books")
				.file(file("Night Watch.json", "{...}"))
				.param("description", "A dark tale.")
				.param("category", "Horror")
				.param("tags", "Night,Ghosts"))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/books/night-watch")))
				.andExpect(jsonPath("$.id").value("night-watch"))
				.andExpect(jsonPath("$.title").value("Uploaded Quest"))
				.andExpect(jsonPath("$.playable").value(true))
				.andExpect(jsonPath("$.category").value("Horror"))
				.andExpect(jsonPath("$.description").value("A dark tale."))
				.andExpect(jsonPath("$.tags", hasSize(2)));

		mvc.perform(get("/api/books/night-watch")).andExpect(status().isOk());
	}

	@Test
	void adds_a_book_without_metadata() throws Exception {
		mvc.perform(multipart("/api/books").file(file("plain.json", "{...}")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.category").value(nullValue()));
	}

	@Test
	void refuses_a_file_that_is_not_a_book() throws Exception {
		mvc.perform(multipart("/api/books").file(file("broken.json", "not a book")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.title").value("Invalid book file"))
				.andExpect(jsonPath("$.detail").value("The file is not valid JSON"));
	}

	@Test
	void refuses_an_existing_id() throws Exception {
		mvc.perform(multipart("/api/books").file(file("crystal-caverns.json", "{...}")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Book already exists"))
				.andExpect(jsonPath("$.detail", containsString("crystal-caverns")));
	}

	@Test
	void requires_a_file() throws Exception {
		mvc.perform(multipart("/api/books").param("category", "Horror"))
				.andExpect(status().isBadRequest());
	}
}
