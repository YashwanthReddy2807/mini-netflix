package com.netflix.streamingservice.dto;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class StreamingResponse {

    private String movieId;
    private String streamingUrl;   // presigned hls master playlist url
    private String quality;      // avalable qualities
    private long expiredInMinutes;  // url expiry time



}
