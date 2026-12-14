package com.adventure.application.port.in;

import com.adventure.application.exception.GameNotFoundException;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameOverException;
import com.adventure.domain.game.InvalidChoiceException;

public interface MakeChoiceUseCase {

	/**
	 * @param optionIndex zero-based index of the option in the current section
	 * @throws GameNotFoundException   when no game has this id
	 * @throws InvalidChoiceException when the option does not exist
	 * @throws GameOverException      when the game has already ended
	 */
	GameView choose(GameId gameId, int optionIndex);
}
