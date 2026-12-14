package com.adventure.adapter.in.rest.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * @param optionIndex zero-based index of the chosen option, as returned in {@code section.options[].index}
 */
public record ChoiceRequest(@NotNull @Min(0) Integer optionIndex) {
}
