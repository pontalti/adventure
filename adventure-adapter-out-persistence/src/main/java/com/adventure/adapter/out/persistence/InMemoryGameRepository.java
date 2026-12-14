package com.adventure.adapter.out.persistence;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.adventure.application.port.out.GameRepository;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;

/**
 * Keeps game sessions in memory: progress is lost on restart.
 * Enabled with {@code adventure.games.storage=memory}; the default is {@link FileGameRepository}.
 */
@Repository
@ConditionalOnProperty(name = "adventure.games.storage", havingValue = "memory")
public class InMemoryGameRepository implements GameRepository {

	private final Map<GameId, GameSession> games = new ConcurrentHashMap<>();

	@Override
	public void save(GameSession game) {
		games.put(game.id(), game);
	}

	@Override
	public Optional<GameSession> findById(GameId gameId) {
		return Optional.ofNullable(games.get(gameId));
	}
}
