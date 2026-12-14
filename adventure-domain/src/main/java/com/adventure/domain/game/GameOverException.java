package com.adventure.domain.game;

import com.adventure.domain.DomainException;

public final class GameOverException extends DomainException {

	public GameOverException(GameId gameId, GameStatus status) {
		super("Game " + gameId + " is over (" + status + "), no more choices allowed");
	}
}
