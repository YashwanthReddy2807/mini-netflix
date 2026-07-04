package com.netflix.encodingservice.service;


import com.netflix.encodingservice.event.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
public class VideoEventConsumer {

    private final EncodingService encodingService;

    /**
     * listens to video.uploaded kafka topic
     * triggered when video service uploads raw video to s3
     *
     * flow video service-> s3 -> upload->kafka(video.uploaded)
     *                                  ->this consumer
     *                                  ->Encodingservice to ffmpeg
     *                                  ->kafka(video.encoded)
     *
     */



    @KafkaListener(
            topics = "video.uploaded",
            groupId = "encodeing-service-group"
    )
    public void consumeVideoUploadedEvent(VideoUploadedEvent event){
        log.info("consumeVideoUploadedEvent fro movie {} and file {}",event.getMovieId(),event.getOriginalFileName());

        try{
            encodingService.encodeVideo(event);


        }catch (Exception e){
            log.error("file to progess encoding for movie {} {}",event.getMovieId(),e.getMessage());

        }


    }



}
