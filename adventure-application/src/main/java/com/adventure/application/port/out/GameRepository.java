package com.adventure.application.port.out;

import java.util.Optional;

import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;

public interface GameRepository {

	void save(GameSession game);

	Optional<GameSession> findById(GameId gameId);
}
