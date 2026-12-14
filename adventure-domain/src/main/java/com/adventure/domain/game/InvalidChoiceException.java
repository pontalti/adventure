package com.adventure.domain.game;

import com.adventure.domain.DomainException;

public final class InvalidChoiceException extends DomainException {

	public InvalidChoiceException(int sectionId, int optionIndex) {
		super("Section " + sectionId + " has no option at index " + optionIndex);
	}
}
