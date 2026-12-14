package com.adventure.adapter.out.persistence.s3;

import java.net.URI;
import java.time.Duration;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.bind.DefaultValue;

/**
 * Settings of the S3 book storage ({@code adventure.books.storage=s3}).
 *
 * @param endpoint       S3 API of the object store, e.g. {@code http://rustfs:9000}
 * @param region         any region: S3-compatible stores ignore it, but the SDK needs one
 * @param accessKey      access key of the object store
 * @param secretKey      secret key of the object store
 * @param bucket         bucket holding the books; created when missing
 * @param prefix         key prefix of the book files inside the bucket
 * @param seed           copy the provided books into the bucket when it has none yet
 * @param startupTimeout how long to wait for the object store at startup
 */
@ConfigurationProperties("adventure.books.s3")
public record S3BookStorageProperties(
		URI endpoint,
		@DefaultValue("us-east-1") String region,
		String accessKey,
		String secretKey,
		@DefaultValue("adventure-books") String bucket,
		@DefaultValue("books/") String prefix,
		@DefaultValue("true") boolean seed,
		@DefaultValue("60s") Duration startupTimeout) {

	public S3BookStorageProperties {
		if (endpoint == null) {
			throw new IllegalArgumentException("adventure.books.s3.endpoint is required when adventure.books.storage=s3");
		}
		prefix = prefix == null || prefix.isBlank() ? "" : prefix.endsWith("/") ? prefix : prefix + "/";
	}
}
