/**
 * Driven adapter: reads and writes the JSON book format, keeps books in files or in an
 * S3 bucket (RustFS) and saved games in files (or in memory).
 * Implements the ports in {@code com.adventure.application.port.out}.
 */
package com.adventure.adapter.out.persistence;
