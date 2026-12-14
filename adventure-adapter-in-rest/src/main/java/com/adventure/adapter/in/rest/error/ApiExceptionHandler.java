package com.adventure.adapter.in.rest.error;

import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

import com.adventure.adapter.in.rest.dto.ViolationResponse;
import com.adventure.application.exception.DuplicateBookException;
import com.adventure.application.exception.InvalidBookFileException;
import com.adventure.application.exception.NotFoundException;
import com.adventure.domain.book.InvalidBookException;
import com.adventure.domain.game.GameOverException;
import com.adventure.domain.game.InvalidChoiceException;

/**
 * Maps exceptions to RFC 9457 problem details. Spring MVC errors (validation, malformed
 * JSON, bad path variables) are handled by {@link ResponseEntityExceptionHandler} as 400.
 */
@RestControllerAdvice
public class ApiExceptionHandler extends ResponseEntityExceptionHandler {

	/** 422; referenced by code because its enum constant was renamed across Spring versions. */
	private static final HttpStatusCode UNPROCESSABLE = HttpStatusCode.valueOf(422);

	@ExceptionHandler(NotFoundException.class)
	ProblemDetail handleNotFound(NotFoundException e) {
		return problem(HttpStatus.NOT_FOUND, "Not found", e.getMessage());
	}

	@ExceptionHandler(InvalidBookException.class)
	ProblemDetail handleInvalidBook(InvalidBookException e) {
		ProblemDetail problem = problem(UNPROCESSABLE, "Invalid book",
				"Book '" + e.bookId() + "' cannot be played");
		problem.setProperty("violations", ViolationResponse.from(e.violations()));
		return problem;
	}

	@ExceptionHandler(InvalidBookFileException.class)
	ProblemDetail handleInvalidBookFile(InvalidBookFileException e) {
		return problem(HttpStatus.BAD_REQUEST, "Invalid book file", e.getMessage());
	}

	@ExceptionHandler(DuplicateBookException.class)
	ProblemDetail handleDuplicateBook(DuplicateBookException e) {
		return problem(HttpStatus.CONFLICT, "Book already exists", e.getMessage());
	}

	@ExceptionHandler(InvalidChoiceException.class)
	ProblemDetail handleInvalidChoice(InvalidChoiceException e) {
		return problem(UNPROCESSABLE, "Invalid choice", e.getMessage());
	}

	@ExceptionHandler(GameOverException.class)
	ProblemDetail handleGameOver(GameOverException e) {
		return problem(HttpStatus.CONFLICT, "Game over", e.getMessage());
	}

	private static ProblemDetail problem(HttpStatusCode status, String title, String detail) {
		ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
		problem.setTitle(title);
		return problem;
	}
}
