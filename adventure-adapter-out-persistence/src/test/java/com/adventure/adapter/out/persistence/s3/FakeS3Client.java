package com.adventure.adapter.out.persistence.s3;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.core.exception.SdkClientException;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.CreateBucketRequest;
import software.amazon.awssdk.services.s3.model.CreateBucketResponse;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.model.HeadBucketRequest;
import software.amazon.awssdk.services.s3.model.HeadBucketResponse;
import software.amazon.awssdk.services.s3.model.ListBucketsResponse;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Response;
import software.amazon.awssdk.services.s3.model.NoSuchBucketException;
import software.amazon.awssdk.services.s3.model.NoSuchKeyException;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectResponse;
import software.amazon.awssdk.services.s3.model.S3Object;

/**
 * In-memory S3 implementing the few operations the repository uses
 * (every other {@link S3Client} method throws {@link UnsupportedOperationException}).
 */
final class FakeS3Client implements S3Client {

	private final Set<String> buckets = new HashSet<>();
	private final Map<String, byte[]> objects = new TreeMap<>();
	private int unavailableCalls;
	private int listBucketsCalls;

	/** The next {@code calls} connection attempts fail, as when the store is still starting. */
	FakeS3Client unavailableFor(int calls) {
		this.unavailableCalls = calls;
		return this;
	}

	boolean hasBucket(String bucket) {
		return buckets.contains(bucket);
	}

	byte[] object(String bucket, String key) {
		return objects.get(bucket + "/" + key);
	}

	Set<String> keys(String bucket) {
		Set<String> keys = new HashSet<>();
		objects.keySet().stream()
				.filter(path -> path.startsWith(bucket + "/"))
				.forEach(path -> keys.add(path.substring(bucket.length() + 1)));
		return keys;
	}

	void putDirectly(String bucket, String key, byte[] content) {
		buckets.add(bucket);
		objects.put(bucket + "/" + key, content);
	}

	int listBucketsCalls() {
		return listBucketsCalls;
	}

	@Override
	public ListBucketsResponse listBuckets() {
		listBucketsCalls++;
		if (unavailableCalls > 0) {
			unavailableCalls--;
			throw SdkClientException.create("Connection refused");
		}
		return ListBucketsResponse.builder().build();
	}

	@Override
	public HeadBucketResponse headBucket(HeadBucketRequest request) {
		if (!buckets.contains(request.bucket())) {
			throw NoSuchBucketException.builder().statusCode(404).message("No such bucket").build();
		}
		return HeadBucketResponse.builder().build();
	}

	@Override
	public CreateBucketResponse createBucket(CreateBucketRequest request) {
		buckets.add(request.bucket());
		return CreateBucketResponse.builder().build();
	}

	@Override
	public ListObjectsV2Response listObjectsV2(ListObjectsV2Request request) {
		String prefix = request.bucket() + "/" + (request.prefix() == null ? "" : request.prefix());
		var contents = objects.keySet().stream()
				.filter(path -> path.startsWith(prefix))
				.map(path -> S3Object.builder().key(path.substring(request.bucket().length() + 1)).build())
				.toList();
		return ListObjectsV2Response.builder().contents(contents).isTruncated(false).build();
	}

	@Override
	public PutObjectResponse putObject(PutObjectRequest request, RequestBody body) {
		if (!buckets.contains(request.bucket())) {
			throw NoSuchBucketException.builder().statusCode(404).message("No such bucket").build();
		}
		try (InputStream input = body.contentStreamProvider().newStream()) {
			objects.put(request.bucket() + "/" + request.key(), input.readAllBytes());
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
		return PutObjectResponse.builder().build();
	}

	@Override
	public ResponseBytes<GetObjectResponse> getObjectAsBytes(GetObjectRequest request) {
		byte[] content = objects.get(request.bucket() + "/" + request.key());
		if (content == null) {
			throw NoSuchKeyException.builder().statusCode(404).message("No such key").build();
		}
		return ResponseBytes.fromByteArray(GetObjectResponse.builder().build(), content);
	}

	@Override
	public String serviceName() {
		return "s3";
	}

	@Override
	public void close() {
	}
}
