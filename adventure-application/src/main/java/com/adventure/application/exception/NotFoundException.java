package com.adventure.application.exception;

/**
 * A requested resource does not exist.
 */
public abstract class NotFoundException extends RuntimeException {

	protected NotFoundException(String message) {
		super(message);
	}
}
