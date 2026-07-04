package com.netflix.streamingservice.service;

import com.netflix.streamingservice.event.VideoEncodedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
@Slf4j
public class VideoEncodedEventConsumer {

    private final RedisTemplate<String, String> redisTemplate;

    private static final String MASTER_PLAYLIST_KEY_PREFIX = "streaming:playlist:";

    @KafkaListener(
            topics = "video.encoded",
            groupId = "streaming-service-group"
    )
    public void consumeVideoEncodedEvent(VideoEncodedEvent event) {

        log.info("Consumed encoded video event");
        log.info("Movie ID          : {}", event.getMovieId());
        log.info("Success           : {}", event.isSuccess());
        log.info("HLS URL           : {}", event.getHlsUrl());
        log.info("Master Playlist   : {}", event.getMasterPlaylistKey());

        if (!event.isSuccess()) {
            log.error("Encoding failed for movie {} : {}",
                    event.getMovieId(),
                    event.getErrorMessage());
            return;
        }

        if (event.getMasterPlaylistKey() == null ||
                event.getMasterPlaylistKey().isBlank()) {

            log.error("Master playlist key is NULL for movie {}",
                    event.getMovieId());

            return;
        }

        String cacheKey = MASTER_PLAYLIST_KEY_PREFIX + event.getMovieId();

        redisTemplate.opsForValue().set(
                cacheKey,
                event.getMasterPlaylistKey()
        );

        log.info("Stored playlist in Redis");
        log.info("Redis Key   : {}", cacheKey);
        log.info("Redis Value : {}", event.getMasterPlaylistKey());
    }
}