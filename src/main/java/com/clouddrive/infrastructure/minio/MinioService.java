package com.clouddrive.infrastructure.minio;

import io.minio.ComposeObjectArgs;
import io.minio.ComposeSource;
import io.minio.GetObjectArgs;
import io.minio.GetPresignedObjectUrlArgs;
import io.minio.MakeBucketArgs;
import io.minio.MinioClient;
import io.minio.PutObjectArgs;
import io.minio.RemoveObjectArgs;
import io.minio.StatObjectArgs;
import io.minio.http.Method;
import java.io.InputStream;
import java.util.List;
import java.util.concurrent.TimeUnit;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class MinioService {

	private final MinioClient minioClient;

	public void ensureBucketExists(String bucket) {
		try {
			boolean exists = minioClient.bucketExists(io.minio.BucketExistsArgs.builder().bucket(bucket).build());
			if (!exists) {
				minioClient.makeBucket(MakeBucketArgs.builder().bucket(bucket).build());
			}
		} catch (Exception e) {
			throw new IllegalStateException("Failed to ensure bucket exists", e);
		}
	}

	public void putObject(String bucket, String objectName, InputStream inputStream, long size, String contentType) {
		try {
			minioClient.putObject(PutObjectArgs.builder()
				.bucket(bucket)
				.object(objectName)
				.stream(inputStream, size, -1)
				.contentType(contentType)
				.build());
		} catch (Exception e) {
			throw new IllegalStateException("Failed to upload object", e);
		}
	}

	public String presignedGetUrl(String bucket, String objectName, int expiresSeconds) {
		try {
			return minioClient.getPresignedObjectUrl(GetPresignedObjectUrlArgs.builder()
				.method(Method.GET)
				.bucket(bucket)
				.object(objectName)
				.expiry(expiresSeconds, TimeUnit.SECONDS)
				.build());
		} catch (Exception e) {
			throw new IllegalStateException("Failed to create presigned URL", e);
		}
	}

	public InputStream getObject(String bucket, String objectName) {
		try {
			return minioClient.getObject(GetObjectArgs.builder().bucket(bucket).object(objectName).build());
		} catch (Exception e) {
			throw new IllegalStateException("Failed to get object", e);
		}
	}

	public void removeObject(String bucket, String objectName) {
		try {
			minioClient.removeObject(RemoveObjectArgs.builder().bucket(bucket).object(objectName).build());
		} catch (Exception e) {
			throw new IllegalStateException("Failed to remove object", e);
		}
	}

	public void composeObject(String bucket, String targetObject, List<ComposeSource> sources) {
		try {
			minioClient.composeObject(ComposeObjectArgs.builder().bucket(bucket).object(targetObject).sources(sources).build());
		} catch (Exception e) {
			throw new IllegalStateException("Failed to compose object", e);
		}
	}

	public boolean exists(String bucket, String objectName) {
		try {
			minioClient.statObject(StatObjectArgs.builder().bucket(bucket).object(objectName).build());
			return true;
		} catch (Exception ex) {
			return false;
		}
	}

	public MinioClient client() {
		return minioClient;
	}
}
