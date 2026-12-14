package com.adventure.domain;

/**
 * Base type for business rule violations raised by the domain.
 */
public abstract class DomainException extends RuntimeException {

	protected DomainException(String message) {
		super(message);
	}
}
