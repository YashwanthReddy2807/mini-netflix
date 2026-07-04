package com.netflix.streamingservice.service;

import com.netflix.streamingservice.dto.StreamingResponse;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.ResponseInputStream;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.time.Duration;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class StreamingService {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final RedisTemplate<String, String> redisTemplate;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${aws.s3.presigned-url-expiry}")
    private long presignedUrlExpiry;

    private static final String STREAMING_URL_CACHE_PREFIX = "streaming:url:";

    /**
     * Normalize the bucket name once at startup so every method downstream
     * uses a clean value instead of trimming/stripping it repeatedly (and
     * risking a spot that gets missed, like readFromS3 did before).
     * strip() is used instead of trim() because trim() only removes
     * characters <= U+0020 and will NOT remove non-breaking spaces
     * (U+00A0), which is a common artifact of copy-pasting bucket names
     * out of the AWS console.
     */
    @PostConstruct
    private void normalizeBucketName() {
        String original = bucketName;
        bucketName = bucketName == null ? null : bucketName.strip();

        if (!original.equals(bucketName)) {
            log.warn("Bucket name had leading/trailing whitespace and was normalized. " +
                    "Original: '{}' -> Cleaned: '{}'", original, bucketName);
        }
    }

    /**
     * Get streaming URL for a movie.
     */
    public StreamingResponse getStreamingUrl(String movieId, String playlistKey) {

        log.info("Getting streaming URL for movie {}", movieId);

        String cacheKey = STREAMING_URL_CACHE_PREFIX + movieId;

        // Check Redis cache
        String cachedUrl = redisTemplate.opsForValue().get(cacheKey);

        if (cachedUrl != null) {
            log.info("Streaming URL found in cache for movie {}", movieId);

            return new StreamingResponse(
                    movieId,
                    cachedUrl,
                    "1080,720,480,360",
                    presignedUrlExpiry
            );
        }

        // Generate new pre-signed URL
        log.info("Generating new pre-signed URL for movie {}", movieId);

        String presignedUrl = generatePresignedUrl(playlistKey);

        // Cache for 55 minutes
        redisTemplate.opsForValue().set(
                cacheKey,
                presignedUrl,
                Duration.ofMinutes(55)
        );

        log.info("Cached streaming URL for movie {}", movieId);

        return new StreamingResponse(
                movieId,
                presignedUrl,
                "1080,720,480,360",
                presignedUrlExpiry
        );
    }

    /**
     * Generate a pre-signed S3 URL.
     */
    public String generatePresignedUrl(String key) {

        log.info("Bucket Name : '{}'", bucketName);
        log.info("Object Key  : '{}'", key);

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(key)
                .build();

        GetObjectPresignRequest presignRequest =
                GetObjectPresignRequest.builder()
                        .signatureDuration(Duration.ofMinutes(presignedUrlExpiry))
                        .getObjectRequest(getObjectRequest)
                        .build();

        String url = s3Presigner
                .presignGetObject(presignRequest)
                .url()
                .toString();

        log.info("Generated URL : {}", url);

        return url;
    }

    /**
     * Remove cached URL when video is updated.
     */
    public void invalidateCache(String movieId) {

        String cacheKey = STREAMING_URL_CACHE_PREFIX + movieId;

        redisTemplate.delete(cacheKey);

        log.info("Invalidated cache for movie {}", movieId);
    }

    /**
     * Returns an M3U8 playlist whose segment URLs are individually signed.
     */
    public String getSignedPlaylist(String movieId, String playlistPath) {

        log.info("Generating signed playlist for movie {}", movieId);

        String basePath =
                playlistPath.substring(0, playlistPath.lastIndexOf("/") + 1);

        String m3u8Content = readFromS3(playlistPath);

        return rewriteM3u8SignedUrls(m3u8Content, basePath);
    }

    /**
     * Replace each TS/playlist reference with a signed URL.
     */
    private String rewriteM3u8SignedUrls(String m3u8Content, String basePath) {

        StringBuilder rewritten = new StringBuilder();

        for (String line : m3u8Content.split("\n")) {

            String trimmed = line.trim();

            // Keep comments and empty lines unchanged
            if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                rewritten.append(line).append("\n");
                continue;
            }

            String fullKey = basePath + trimmed;

            String signedUrl = generatePresignedUrl(fullKey);

            rewritten.append(signedUrl).append("\n");
        }

        return rewritten.toString();
    }

    /**
     * Read a file from S3.
     */
    private String readFromS3(String s3Key) {

        GetObjectRequest request = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3Key)
                .build();

        try (ResponseInputStream<GetObjectResponse> response =
                     s3Client.getObject(request);
             BufferedReader reader =
                     new BufferedReader(new InputStreamReader(response))) {

            return reader.lines().collect(Collectors.joining("\n"));

        } catch (IOException e) {
            throw new RuntimeException(
                    "Failed to read file from S3: " + s3Key,
                    e
            );
        }
    }
}