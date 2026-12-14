package com.adventure.adapter.out.persistence;

import static java.nio.file.StandardCopyOption.ATOMIC_MOVE;
import static java.nio.file.StandardCopyOption.REPLACE_EXISTING;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Repository;

import com.adventure.adapter.out.persistence.json.GameDocument;
import com.adventure.application.port.out.GameRepository;
import com.adventure.domain.game.GameId;
import com.adventure.domain.game.GameSession;

import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * Stores every game as a JSON file ({@code <directory>/<gameId>.json}), so progress
 * survives a restart of the application.
 * <p>
 * Writes go to a temporary file first and are then moved over the old one, so a crash
 * in the middle of a save never leaves a half-written game behind.
 * <p>
 * Default adapter; {@code adventure.games.storage=memory} switches back to
 * {@link InMemoryGameRepository}.
 */
@Repository
@ConditionalOnProperty(name = "adventure.games.storage", havingValue = "file", matchIfMissing = true)
public class FileGameRepository implements GameRepository {

	private static final Logger log = LoggerFactory.getLogger(FileGameRepository.class);

	private final ObjectMapper mapper;
	private final Path directory;

	public FileGameRepository(ObjectMapper mapper,
			@Value("${adventure.games.directory:data/games}") String directory) {
		this.mapper = Objects.requireNonNull(mapper, "mapper");
		this.directory = Path.of(directory).toAbsolutePath().normalize();
		try {
			Files.createDirectories(this.directory);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot create the games directory " + this.directory, e);
		}
		log.info("Storing games in '{}'", this.directory);
	}

	@Override
	public void save(GameSession game) {
		Path target = fileOf(game.id());
		try {
			Path temporary = Files.createTempFile(directory, game.id().toString(), ".tmp");
			mapper.writeValue(temporary.toFile(), GameDocument.from(game));
			Files.move(temporary, target, REPLACE_EXISTING, ATOMIC_MOVE);
		} catch (IOException e) {
			throw new UncheckedIOException("Cannot save game " + game.id(), e);
		}
	}

	@Override
	public Optional<GameSession> findById(GameId gameId) {
		Path file = fileOf(gameId);
		if (!Files.isRegularFile(file)) {
			return Optional.empty();
		}
		try {
			return Optional.of(mapper.readValue(file.toFile(), GameDocument.class).toDomain());
		} catch (JacksonException | IllegalArgumentException | NullPointerException e) {
			log.warn("Ignoring unreadable game file '{}': {}", file.getFileName(), e.getMessage());
			return Optional.empty();
		}
	}

	/** The id is a UUID, so it is always a safe file name (no path traversal). */
	private Path fileOf(GameId gameId) {
		return directory.resolve(gameId + ".json");
	}
}
