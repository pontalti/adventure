package com.adventure.adapter.in.rest.dto;

import java.util.List;

import com.adventure.domain.book.BookViolation;

public record ViolationResponse(String rule, String message) {

	public static List<ViolationResponse> from(List<BookViolation> violations) {
		return violations.stream()
				.map(violation -> new ViolationResponse(violation.rule().name(), violation.message()))
				.toList();
	}
}
