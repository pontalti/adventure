package com.adventure;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import com.jayway.jsonpath.JsonPath;

/**
 * End-to-end over the real wiring and the real book files.
 */
// Saved games and uploaded books go to the build folder, not to the developer's data/ directory
@SpringBootTest(properties = { "adventure.games.directory=target/test-games",
		"adventure.books.upload-directory=target/test-uploads/${random.uuid}" })
@AutoConfigureMockMvc
class AdventureApiTests {

	private static final String DEMO_BOOK = "demo-lost-temple";

	@Autowired
	private MockMvc mvc;

	@Test
	void lists_all_loaded_books() throws Exception {
		mvc.perform(get("/api/books"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$", hasSize(4)))
				.andExpect(jsonPath("$[*].id", hasItem("the-prisoner")))
				.andExpect(jsonPath("$[*].id", hasItem(DEMO_BOOK)));
	}

	@Test
	void refuses_to_play_a_provided_book_that_breaks_the_rules() throws Exception {
		mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bookId": "the-prisoner"}
						"""))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.violations[0].rule").value("NON_ENDING_SECTION_WITHOUT_OPTIONS"));
	}

	@Test
	void plays_the_demo_book_to_the_treasure() throws Exception {
		String gameId = startDemo();

		choose(gameId, 0).andExpect(jsonPath("$.section.id").value(20)); // main gate
		choose(gameId, 1).andExpect(jsonPath("$.section.id").value(50)); // dark tiles
		choose(gameId, 1).andExpect(jsonPath("$.section.id").value(80)); // offering
		choose(gameId, 0) // riddle
				.andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.section.id").value(1000))
				.andExpect(jsonPath("$.health").value(10));
	}

	@Test
	void heals_at_the_spring() throws Exception {
		String gameId = startDemo();

		choose(gameId, 0); // main gate
		choose(gameId, 0).andExpect(jsonPath("$.health").value(4)); // darts -6
		choose(gameId, 0) // spring +4
				.andExpect(jsonPath("$.health").value(8))
				.andExpect(jsonPath("$.lastConsequence.type").value("GAIN_HEALTH"));
	}

	@Test
	void dies_when_health_reaches_zero() throws Exception {
		String gameId = startDemo();

		choose(gameId, 0); // main gate
		choose(gameId, 0); // darts -6 → 4
		choose(gameId, 1); // push on
		choose(gameId, 0) // falling stones -4 → 0
				.andExpect(jsonPath("$.status").value("DEAD"))
				.andExpect(jsonPath("$.health").value(0))
				.andExpect(jsonPath("$.section.id").value(70));

		choose(gameId, 1).andExpect(status().isConflict());
	}

	@Test
	void allows_the_angular_dev_server() throws Exception {
		mvc.perform(options("/api/books")
				.header(HttpHeaders.ORIGIN, "http://localhost:4200")
				.header(HttpHeaders.ACCESS_CONTROL_REQUEST_METHOD, "GET"))
				.andExpect(status().isOk())
				.andExpect(header().string(HttpHeaders.ACCESS_CONTROL_ALLOW_ORIGIN, "http://localhost:4200"));
	}

	@Test
	void exposes_the_openapi_document() throws Exception {
		mvc.perform(get("/v3/api-docs"))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.paths['/api/books']").exists());
	}

	private String startDemo() throws Exception {
		String body = mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
				.content("{\"bookId\": \"" + DEMO_BOOK + "\"}"))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.gameId");
	}

	private ResultActions choose(String gameId, int optionIndex) throws Exception {
		return mvc.perform(post("/api/games/{id}/choices", gameId).contentType(MediaType.APPLICATION_JSON)
				.content("{\"optionIndex\": " + optionIndex + "}"));
	}
}
