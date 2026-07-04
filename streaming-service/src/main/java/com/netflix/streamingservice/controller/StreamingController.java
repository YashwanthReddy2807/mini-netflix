package com.netflix.streamingservice.controller;


import com.netflix.streamingservice.dto.StreamingResponse;
import com.netflix.streamingservice.service.StreamingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/stream")
@Slf4j
@RequiredArgsConstructor
@CrossOrigin(origins = "http://localhost:5500")
public class StreamingController {
    private final StreamingService streamingService;
    private final RedisTemplate<String,String> redisTemplate;

    private static final String MASTER_PLAYLIST_KEY_PREFIX="streaming:playlist:";

    /**
     * get streaming url for a movie
     * returns presigned hls master playlist url
     *
     * get /api/v1/stream/{movieId}
     */


    @GetMapping("/{movieId}")
    public ResponseEntity<StreamingResponse> getStreamingUrl(
            @PathVariable String movieId
    ){

        log.info("stream request for maovie:{}",movieId);
        String playlistKey=redisTemplate.opsForValue().get(MASTER_PLAYLIST_KEY_PREFIX+movieId);
        if(playlistKey==null){
            return ResponseEntity.notFound().build();
        }
        StreamingResponse response=streamingService.getStreamingUrl(movieId,playlistKey);
        return ResponseEntity.ok(response);

    }

    /**
     * server signed m3u8 playlist content
     * called by hls for each quality playlist.
     *
     * @param movieId
     * @param path
     * @return
     */

    @GetMapping("/{movieId}/playlist")
    public ResponseEntity<String>   getSignedPlaylist(
            @PathVariable String movieId,
            @RequestParam String path
    ){
        String signedPlaylist=streamingService.getSignedPlaylist(movieId,path);
        return ResponseEntity.ok().header("content-type","application/x-mpegURL").body(signedPlaylist);
    }


}
