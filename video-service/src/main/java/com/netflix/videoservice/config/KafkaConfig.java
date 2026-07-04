package com.netflix.videoservice.config;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

@Configuration
public class KafkaConfig {

    //published when video is uploaded to s3
    // encoding service consume this
    @Bean
    public NewTopic videoUploadedTopic(){
        return TopicBuilder.name("video.uploaded").partitions(1).replicas(1).build();

    }

    //publish then encodeding is completed
    //
    @Bean
    public NewTopic videoEncodedTopic(){
        return TopicBuilder.name("video.encoded").partitions(1).replicas(1).build();
    }

}
