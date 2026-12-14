package com.adventure.application.port.in;

import com.adventure.application.exception.GameNotFoundException;
import com.adventure.domain.game.GameId;

public interface GetGameUseCase {

	/**
	 * Returns the current state of a game, e.g. to resume it.
	 *
	 * @throws GameNotFoundException when no game has this id
	 */
	GameView getGame(GameId gameId);
}
