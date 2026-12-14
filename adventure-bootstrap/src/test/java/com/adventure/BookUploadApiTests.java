package com.adventure;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItem;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.IOException;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

/**
 * Objective 5 end-to-end: uploads the provided files through the real wiring.
 * Runs in its own context (own upload folder), since it adds books to the library.
 */
@SpringBootTest(properties = { "adventure.games.directory=target/test-games",
		"adventure.books.upload-directory=target/test-uploads/${random.uuid}",
		"adventure.test.context=upload" })
@AutoConfigureMockMvc
class BookUploadApiTests {

	@Autowired
	private MockMvc mvc;

	private static MockMultipartFile providedBook(String resource, String uploadedName) throws IOException {
		byte[] content = new ClassPathResource("books/" + resource).getContentAsByteArray();
		return new MockMultipartFile("file", uploadedName, MediaType.APPLICATION_JSON_VALUE, content);
	}

	@Test
	void uploads_a_playable_book_and_plays_it() throws Exception {
		String name = "temple-" + UUID.randomUUID().toString().substring(0, 8);

		mvc.perform(multipart("/api/books")
				.file(providedBook("demo-lost-temple.json", name + ".json"))
				.param("category", "Adventure"))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.id").value(name))
				.andExpect(jsonPath("$.playable").value(true))
				.andExpect(jsonPath("$.category").value("Adventure"));

		mvc.perform(get("/api/books")).andExpect(jsonPath("$[*].id", hasItem(name)));
		mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
				.content("{\"bookId\": \"" + name + "\"}"))
				.andExpect(status().isCreated());
	}

	@Test
	void uploads_a_book_breaking_the_rules_and_reports_why() throws Exception {
		mvc.perform(multipart("/api/books").file(providedBook("the-prisoner.json", "prisoner-copy.json")))
				.andExpect(status().isCreated())
				.andExpect(jsonPath("$.playable").value(false))
				.andExpect(jsonPath("$.violations[0].rule").value("NON_ENDING_SECTION_WITHOUT_OPTIONS"));
	}

	@Test
	void refuses_the_empty_dragon_quest_file() throws Exception {
		mvc.perform(multipart("/api/books").file(providedBook("dragon-quest.json", "dragon-quest.json")))
				.andExpect(status().isBadRequest())
				.andExpect(jsonPath("$.detail").value("The file is empty"));
	}

	@Test
	void refuses_a_provided_book_uploaded_again() throws Exception {
		mvc.perform(multipart("/api/books").file(providedBook("crystal-caverns.json", "crystal-caverns.json")))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.detail", containsString("crystal-caverns")));
	}
}
