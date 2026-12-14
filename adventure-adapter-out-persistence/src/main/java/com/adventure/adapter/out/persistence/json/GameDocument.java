package com.adventure.adapter.out.persistence.json;

import java.util.List;
import java.util.UUID;

import com.adventure.adapter.out.persistence.json.BookDocument.ConsequenceDocument;
import com.adventure.domain.book.BookId;
import com.adventure.domain.book.Consequence;
import com.adventure.domain.book.ConsequenceType;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;
import com.adventure.domain.game.GameStatus;
import com.adventure.domain.game.Health;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * JSON shape of a saved game. Kept separate from the domain so the stored format
 * can evolve without touching {@link GameSession}.
 *
 * @param lastConsequence {@code null} when the last choice had none
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GameDocument(String gameId, String bookId, int currentSectionId, int health, String status,
		List<Integer> path, ConsequenceDocument lastConsequence) {

	public static GameDocument from(GameSession game) {
		ConsequenceDocument consequence = game.lastConsequence()
				.map(c -> new ConsequenceDocument(c.type().name(), c.value(), c.text()))
				.orElse(null);
		return new GameDocument(game.id().toString(), game.bookId().value(), game.currentSectionId(),
				game.health().points(), game.status().name(), game.path(), consequence);
	}

	/**
	 * @throws IllegalArgumentException when a stored value is not valid any more
	 */
	public GameSession toDomain() {
		Consequence consequence = lastConsequence == null ? null
				: new Consequence(ConsequenceType.valueOf(lastConsequence.type()), lastConsequence.value(),
						lastConsequence.text());
		return GameSession.restore(new GameId(UUID.fromString(gameId)), new BookId(bookId), currentSectionId,
				new Health(health), GameStatus.valueOf(status), path == null ? List.of() : path, consequence);
	}
}
