package com.adventure.adapter.in.rest;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.nullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.jayway.jsonpath.JsonPath;

@WebMvcTest(GameController.class)
@Import(RestTestConfiguration.class)
class GameControllerTest {

	@Autowired
	private MockMvc mvc;

	@Test
	void starts_a_game() throws Exception {
		mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bookId": "crystal-caverns"}
						"""))
				.andExpect(status().isCreated())
				.andExpect(header().string("Location", containsString("/api/games/")))
				.andExpect(jsonPath("$.bookTitle").value("The Crystal Caverns"))
				.andExpect(jsonPath("$.health").value(10))
				.andExpect(jsonPath("$.status").value("IN_PROGRESS"))
				.andExpect(jsonPath("$.section.id").value(1))
				.andExpect(jsonPath("$.section.options", hasSize(2)))
				.andExpect(jsonPath("$.section.options[0].index").value(0))
				.andExpect(jsonPath("$.section.options[0].description").value("Cross the bridge"))
				.andExpect(jsonPath("$.section.options[0].consequence").doesNotExist())
				.andExpect(jsonPath("$.lastConsequence").value(nullValue()));
	}

	@Test
	void refuses_an_invalid_book_with_its_violations() throws Exception {
		mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bookId": "pirates-jade-sea"}
						"""))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.title").value("Invalid book"))
				.andExpect(jsonPath("$.violations", hasSize(2)));
	}

	@Test
	void returns_404_for_an_unknown_book() throws Exception {
		mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bookId": "unknown"}
						"""))
				.andExpect(status().isNotFound());
	}

	@Test
	void requires_a_book_id() throws Exception {
		mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON).content("{}"))
				.andExpect(status().isBadRequest());
	}

	@Test
	void applies_a_choice() throws Exception {
		String gameId = startCrystalCaverns();

		mvc.perform(choice(gameId, 0))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.section.id").value(20))
				.andExpect(jsonPath("$.health").value(6))
				.andExpect(jsonPath("$.lastConsequence.type").value("LOSE_HEALTH"))
				.andExpect(jsonPath("$.lastConsequence.value").value(4))
				.andExpect(jsonPath("$.path", hasSize(2)));
	}

	@Test
	void finishes_the_game_on_an_ending() throws Exception {
		String gameId = startCrystalCaverns();

		mvc.perform(choice(gameId, 1))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.status").value("COMPLETED"))
				.andExpect(jsonPath("$.section.type").value("END"));
	}

	@Test
	void rejects_choices_after_the_end() throws Exception {
		String gameId = startCrystalCaverns();
		mvc.perform(choice(gameId, 1));

		mvc.perform(choice(gameId, 0))
				.andExpect(status().isConflict())
				.andExpect(jsonPath("$.title").value("Game over"));
	}

	@Test
	void rejects_an_option_that_does_not_exist() throws Exception {
		String gameId = startCrystalCaverns();

		mvc.perform(choice(gameId, 7))
				.andExpect(status().is(422))
				.andExpect(jsonPath("$.title").value("Invalid choice"));
	}

	@Test
	void rejects_a_negative_option_index() throws Exception {
		String gameId = startCrystalCaverns();

		mvc.perform(choice(gameId, -1)).andExpect(status().isBadRequest());
	}

	@Test
	void gets_the_current_state_of_a_game() throws Exception {
		String gameId = startCrystalCaverns();
		mvc.perform(choice(gameId, 0));

		mvc.perform(get("/api/games/{id}", gameId))
				.andExpect(status().isOk())
				.andExpect(jsonPath("$.gameId").value(gameId))
				.andExpect(jsonPath("$.section.id").value(20));
	}

	@Test
	void returns_404_for_an_unknown_game() throws Exception {
		mvc.perform(get("/api/games/{id}", UUID.randomUUID())).andExpect(status().isNotFound());
	}

	@Test
	void returns_400_for_a_malformed_game_id() throws Exception {
		mvc.perform(get("/api/games/not-a-uuid")).andExpect(status().isBadRequest());
	}

	private String startCrystalCaverns() throws Exception {
		String body = mvc.perform(post("/api/games").contentType(MediaType.APPLICATION_JSON)
				.content("""
						{"bookId": "crystal-caverns"}
						"""))
				.andExpect(status().isCreated())
				.andReturn().getResponse().getContentAsString();
		return JsonPath.read(body, "$.gameId");
	}

	private static org.springframework.test.web.servlet.RequestBuilder choice(String gameId, int optionIndex) {
		return post("/api/games/{id}/choices", gameId).contentType(MediaType.APPLICATION_JSON)
				.content("{\"optionIndex\": " + optionIndex + "}");
	}
}
