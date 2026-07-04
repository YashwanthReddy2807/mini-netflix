package com.netflix.encodingservice.event;


import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.services.s3.endpoints.internal.Value;


@Data
@AllArgsConstructor
@NoArgsConstructor
public class VideoEncodedEvent {
    private String movieId;
    private String hlsUrl;  // master playlist url for streaming
    private String masterPlaylistKey;   // s3ckey if master.m3u8
    private boolean success;
    private String errorMessage;  //if encodeing failed

}
