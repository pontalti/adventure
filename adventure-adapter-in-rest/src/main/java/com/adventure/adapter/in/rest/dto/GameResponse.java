package com.adventure.adapter.in.rest.dto;

import java.util.List;
import java.util.stream.IntStream;

import com.adventure.application.port.in.GameView;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.Section;

/**
 * State of a game as shown on the game screen.
 *
 * @param lastConsequence consequence of the last choice, {@code null} when it had none
 */
public record GameResponse(String gameId, String bookId, String bookTitle, int health, String status,
		SectionResponse section, ConsequenceResponse lastConsequence, List<Integer> path) {

	/**
	 * Options expose only their index and text: consequences stay hidden until chosen.
	 *
	 * @param index zero-based index to send back when choosing
	 */
	public record OptionResponse(int index, String description) {
	}

	public record SectionResponse(int id, String text, String type, List<OptionResponse> options) {

		static SectionResponse from(Section section) {
			var options = IntStream.range(0, section.options().size())
					.mapToObj(i -> new OptionResponse(i, section.options().get(i).description()))
					.toList();
			return new SectionResponse(section.id(), section.text(), section.type().name(), options);
		}
	}

	public record ConsequenceResponse(String type, int value, String text) {

		static ConsequenceResponse from(Consequence consequence) {
			return new ConsequenceResponse(consequence.type().name(), consequence.value(), consequence.text());
		}
	}

	public static GameResponse from(GameView game) {
		return new GameResponse(game.gameId().toString(), game.bookId().value(), game.bookTitle(), game.health(),
				game.status().name(), SectionResponse.from(game.currentSection()),
				game.findLastConsequence().map(ConsequenceResponse::from).orElse(null), game.path());
	}
}
