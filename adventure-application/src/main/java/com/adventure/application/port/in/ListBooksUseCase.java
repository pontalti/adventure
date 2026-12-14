package com.adventure.application.port.in;

import java.util.List;

public interface ListBooksUseCase {

	/**
	 * @return matching books sorted by title, valid and invalid alike
	 */
	List<BookOverview> listBooks(BookQuery query);
}
