package com.adventure.domain.game;

/**
 * Player health points. Never goes below zero; zero means the player is dead.
 */
public record Health(int points) {

	public static final int INITIAL_POINTS = 10;

	public Health {
		if (points < 0) {
			throw new IllegalArgumentException("Health must not be negative: " + points);
		}
	}

	public static Health initial() {
		return new Health(INITIAL_POINTS);
	}

	public Health lose(int amount) {
		return new Health(Math.max(0, points - amount));
	}

	public Health gain(int amount) {
		return new Health(points + amount);
	}

	public boolean isDepleted() {
		return points == 0;
	}
}
