package com.adventure.adapter.in.rest;

import java.util.UUID;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.util.UriComponentsBuilder;

import com.adventure.adapter.in.rest.dto.ChoiceRequest;
import com.adventure.adapter.in.rest.dto.GameResponse;
import com.adventure.adapter.in.rest.dto.StartGameRequest;
import com.adventure.application.port.in.GetGameUseCase;
import com.adventure.application.port.in.MakeChoiceUseCase;
import com.adventure.application.port.in.StartGameUseCase;
import com.adventure.domain.book.BookId;
import com.adventure.domain.game.GameId;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/games")
@Tag(name = "Games", description = "Play a book")
public class GameController {

	private final StartGameUseCase startGame;
	private final MakeChoiceUseCase makeChoice;
	private final GetGameUseCase getGame;

	public GameController(StartGameUseCase startGame, MakeChoiceUseCase makeChoice, GetGameUseCase getGame) {
		this.startGame = startGame;
		this.makeChoice = makeChoice;
		this.getGame = getGame;
	}

	@PostMapping
	@Operation(summary = "Start a new game at the beginning of a book")
	public ResponseEntity<GameResponse> start(@Valid @RequestBody StartGameRequest request,
			UriComponentsBuilder uriBuilder) {
		GameResponse game = GameResponse.from(startGame.startGame(new BookId(request.bookId())));
		var location = uriBuilder.path("/api/games/{gameId}").buildAndExpand(game.gameId()).toUri();
		return ResponseEntity.created(location).body(game);
	}

	@GetMapping("/{gameId}")
	@Operation(summary = "Get the current state of a game (e.g. to resume it)")
	public GameResponse get(@PathVariable UUID gameId) {
		return GameResponse.from(getGame.getGame(new GameId(gameId)));
	}

	@PostMapping("/{gameId}/choices")
	@Operation(summary = "Choose an option of the current section")
	public GameResponse choose(@PathVariable UUID gameId, @Valid @RequestBody ChoiceRequest request) {
		return GameResponse.from(makeChoice.choose(new GameId(gameId), request.optionIndex()));
	}
}
