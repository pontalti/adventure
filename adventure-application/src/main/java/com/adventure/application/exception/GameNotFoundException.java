package com.adventure.application.exception;

import com.adventure.domain.game.GameId;

public final class GameNotFoundException extends NotFoundException {

	public GameNotFoundException(GameId gameId) {
		super("Game '" + gameId + "' not found");
	}
}
