package com.adventure.application.support;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

import com.adventure.application.port.out.GameRepository;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;

public final class FakeGameRepository implements GameRepository {

	private final Map<GameId, GameSession> games = new HashMap<>();
	private int saveCount;

	@Override
	public void save(GameSession game) {
		games.put(game.id(), game);
		saveCount++;
	}

	@Override
	public Optional<GameSession> findById(GameId gameId) {
		return Optional.ofNullable(games.get(gameId));
	}

	public int saveCount() {
		return saveCount;
	}
}
