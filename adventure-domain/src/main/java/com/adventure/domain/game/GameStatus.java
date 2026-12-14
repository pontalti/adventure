package com.adventure.domain.game;

public enum GameStatus {
	/** The player is still making choices. */
	IN_PROGRESS,
	/** An ending section was reached. */
	COMPLETED,
	/** Health reached zero. */
	DEAD;

	public boolean isOver() {
		return this != IN_PROGRESS;
	}
}
