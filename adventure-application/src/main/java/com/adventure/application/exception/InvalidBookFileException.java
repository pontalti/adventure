package com.adventure.application.exception;

/**
 * The uploaded file is not a book at all (empty, malformed JSON, required field missing).
 * A file that is a book but breaks the structural rules is accepted and reported instead.
 */
public final class InvalidBookFileException extends RuntimeException {

	public InvalidBookFileException(String message) {
		super(message);
	}

	public InvalidBookFileException(String message, Throwable cause) {
		super(message, cause);
	}
}
