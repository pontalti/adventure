package com.adventure.adapter.out.persistence.s3;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.core.checksums.RequestChecksumCalculation;
import software.amazon.awssdk.core.checksums.ResponseChecksumValidation;
import software.amazon.awssdk.http.urlconnection.UrlConnectionHttpClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;

/**
 * S3 client for an S3-compatible object store such as RustFS. Only active with
 * {@code adventure.books.storage=s3}.
 */
@Configuration(proxyBeanMethods = false)
@ConditionalOnProperty(name = "adventure.books.storage", havingValue = "s3")
@EnableConfigurationProperties(S3BookStorageProperties.class)
public class S3StorageConfiguration {

	@Bean(destroyMethod = "close")
	S3Client s3Client(S3BookStorageProperties properties) {
		return S3Client.builder()
				.endpointOverride(properties.endpoint())
				.region(Region.of(properties.region()))
				.credentialsProvider(StaticCredentialsProvider.create(
						AwsBasicCredentials.create(properties.accessKey(), properties.secretKey())))
				// bucket in the path (http://host/bucket/key): no DNS entry per bucket needed
				.forcePathStyle(true)
				// recent SDKs add integrity checksums by default; S3-compatible stores do not
				// all accept them, so only send them when an operation requires it
				.requestChecksumCalculation(RequestChecksumCalculation.WHEN_REQUIRED)
				.responseChecksumValidation(ResponseChecksumValidation.WHEN_REQUIRED)
				.httpClient(UrlConnectionHttpClient.builder().build())
				.build();
	}
}
