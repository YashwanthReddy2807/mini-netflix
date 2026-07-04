package com.netflix.contentservice.service;

import com.netflix.contentservice.model.VideoStatus;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
@Slf4j
@RequiredArgsConstructor
public class VideoUploadedEncodedEventConsumer {

    private final ContentService contentService;

    @KafkaListener(
            topics = "video.uploaded",
            groupId = "content-service-group"
    )
    public void consumerVideoUploadedEvent(
            @Payload Map<String, Object> payload
    ) {

        log.info("Received video.uploaded event : {}", payload);

        String movieId = String.valueOf(payload.get("movieId"));
        String videoKey = String.valueOf(payload.get("videoKey"));

        contentService.updateVideoKey(movieId, videoKey);

        log.info("Movie {} updated with video key {}", movieId, videoKey);
    }

    @KafkaListener(
            topics = "video.encoded",
            groupId = "content-service-group"
    )
    public void consumeVideoEncodedEvent(
            @Payload Map<String, Object> payload
    ) {

        log.info("Received video.encoded event : {}", payload);

        String movieId = String.valueOf(payload.get("movieId"));
        String hlsUrl = String.valueOf(payload.get("hlsUrl"));

        Boolean success = (Boolean) payload.get("success");

        if (Boolean.TRUE.equals(success)) {

            contentService.updateHlsUrl(movieId, hlsUrl);

            log.info("Movie {} is READY", movieId);

        } else {

            String error = String.valueOf(payload.get("errorMessage"));

            log.error("Encoding failed : {}", error);

            contentService.updateVideoStatus(movieId, VideoStatus.FAILED);
        }
    }
}