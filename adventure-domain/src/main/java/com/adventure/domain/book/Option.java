package com.adventure.domain.book;

import java.util.Objects;
import java.util.Optional;

/**
 * A choice offered at the end of a section.
 *
 * @param description text of the choice
 * @param gotoId      id of the section the choice leads to
 * @param consequence optional effect of the choice, {@code null} when there is none
 */
public record Option(String description, int gotoId, Consequence consequence) {

	public Option {
		Objects.requireNonNull(description, "description");
	}

	public static Option to(String description, int gotoId) {
		return new Option(description, gotoId, null);
	}

	public Optional<Consequence> findConsequence() {
		return Optional.ofNullable(consequence);
	}
}
