package com.adventure.adapter.in.rest;

import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(BookController.class)
@Import(RestTestConfiguration.class)
class BookControllerTest {

	@Autowired
	private MockMvc mvc;

	@Test
	void lists_books_sorted_by_title_with_their_validation() throws Exception {
		mvc.perform(get("/api/books"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(2)))
				.andExpect(jsonPath("$[0].id").value("pirates-jade-sea"))
				.andExpect(jsonPath("$[0].playable").value(false))
				.andExpect(jsonPath("$[0].violations", hasSize(2)))
				.andExpect(jsonPath("$[1].id").value("crystal-caverns"))
				.andExpect(jsonPath("$[1].difficulty").value("EASY"))
				.andExpect(jsonPath("$[1].playable").value(true))
				.andExpect(jsonPath("$[1].sectionCount").value(4));
	}

	@Test
	void searches_by_text() throws Exception {
		mvc.perform(get("/api/books").param("search", "stormrider"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].title").value("The Crystal Caverns"));
	}

	@Test
	void filters_by_difficulty() throws Exception {
		mvc.perform(get("/api/books").param("difficulty", "MEDIUM"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value("pirates-jade-sea"));
	}

	@Test
	void rejects_an_unknown_difficulty() throws Exception {
		mvc.perform(get("/api/books").param("difficulty", "IMPOSSIBLE"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void gets_a_book() throws Exception {
		mvc.perform(get("/api/books/crystal-caverns"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.author").value("Evelyn Stormrider"));
	}

	@Test
	void returns_404_problem_for_an_unknown_book() throws Exception {
		mvc.perform(get("/api/books/unknown"))
				.andExpect(status().isNotFound())
				.andExpect(jsonPath("$.title").value("Not found"))
				.andExpect(jsonPath("$.status").value(404));
	}

	@Test
	void exposes_metadata_and_reading_time() throws Exception {
		mvc.perform(get("/api/books/crystal-caverns"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.description").value("Deep beneath the mountains."))
				.andExpect(jsonPath("$.category").value("Fantasy"))
				.andExpect(jsonPath("$.tags", hasSize(2)))
				.andExpect(jsonPath("$.estimatedMinutes").value(1));
	}

	@Test
	void returns_null_category_and_empty_tags_without_metadata() throws Exception {
		mvc.perform(get("/api/books/pirates-jade-sea"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.category").value(nullValue()))
				.andExpect(jsonPath("$.tags", hasSize(0)))
				.andExpect(jsonPath("$.description").value(""));
	}

	@Test
	void filters_by_category() throws Exception {
		mvc.perform(get("/api/books").param("category", "fantasy"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value("crystal-caverns"));
	}

	@Test
	void searches_tags() throws Exception {
		mvc.perform(get("/api/books").param("search", "crystals"))
				.andExpect(jsonPath("$", hasSize(1)))
				.andExpect(jsonPath("$[0].id").value("crystal-caverns"));
	}
}
