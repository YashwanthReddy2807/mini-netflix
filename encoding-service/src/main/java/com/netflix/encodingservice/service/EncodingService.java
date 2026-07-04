package com.netflix.encodingservice.service;


import com.netflix.encodingservice.event.VideoEncodedEvent;
import com.netflix.encodingservice.event.VideoUploadedEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import javax.xml.stream.events.StartDocument;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.List;

@Service
@Slf4j
@RequiredArgsConstructor
public class EncodingService {

    @Value("${encoding.base-path}")
    private String basePath;

    private final S3Client s3Client;
    private final KafkaTemplate<String, VideoEncodedEvent> kafkaTemplate;

    @Value("${aws.s3.bucket-name}")
    private String bucketName;

    @Value("${ffmpeg.path}")
    private String ffmpegPath;

    private static final String VIDEO_ENCODED_TOPIC = "video.encoded";


    //video qualities to encode
    //formate:resolution bitrate height

    private static final List<int[]> VIDEO_QUALITIES = Arrays.asList(
            new int[]{1920,5000,1080},  //1080-5000k bitrate
            new int[]{1280,2800,720}, //720-2800k bitrate
            new int[]{854,1200,480},  //480-1200k bitrate
            new int[]{640,800,360}     // 360-800k bitrate
    );


    /**
     * main encoding pipeline
     * step 1
     * Download raw video from s3
     * step 2
     * encode video to muitiple quality using ffmpeg
     * stap 3
     * generate hls playlist(.m3u8) for each quality
     * step 4\create anmaster playlist
     * step 5
     * upload all encoded files back to s3
     * step 6
     * publist videoencode event to kafka
     * @param event
     */
    public void encodeVideo(VideoUploadedEvent event){

        log.info("Encoding Video Event for move {}",event.getMovieId());

        // create a unique path for a movie

        String jobPtah=basePath+"/"+event.getMovieId();

        try {
            //create an temp directory
            Files.createDirectories(Paths.get(jobPtah));
            Files.createDirectories(Paths.get(jobPtah+"/encoded"));

            //step 1 download raw video from s3
            String localVideoPath=jobPtah+"/raw_video.mp4";

            downloadFromS3(event.getVideoKey(),localVideoPath);
            log.info("raw video is downloaded from local path {}",event.getMovieId());


            //step 2&3 encode multiple qualities and hls

            for(int[] qualities:VIDEO_QUALITIES) {
                int width = qualities[0];
                int height = qualities[2];
                int bitrate = qualities[1];

                String qualityDir = jobPtah + "/encoded/" + height + "p";
                Files.createDirectories(Paths.get(qualityDir));
                encodeToHLS(localVideoPath, qualityDir, width, height, bitrate);
                log.info("encoded {}p sucessfully", height);
            }
                // step 4: generate master playlist

                String masterPlaylistPath=jobPtah+"/encoded/master.m3u8";
                generateMasterPlaylist(masterPlaylistPath);
                log.info("master playlist generated successfully");

                // step 5 uplaod all resource file to s3
            String encodedPrefix="encoded/"+event.getMovieId()+"/";
            uploadEncodedFileToS3(jobPtah+"/encoded",encodedPrefix);
            log.info("encoded files uploaded successfully");

            // step 6 publish video encoded event

            String masterPlaylistKey = encodedPrefix + "master.m3u8";

            String hlsUrl =
                    "https://"
                            + bucketName
                            + ".s3."
                            + "eu-north-1.amazonaws.com/"
                            + masterPlaylistKey;

            VideoEncodedEvent encodedEvent = new VideoEncodedEvent(
                    event.getMovieId(),
                    hlsUrl,
                    masterPlaylistKey,
                    true,
                    null
            );

            kafkaTemplate.send(
                    VIDEO_ENCODED_TOPIC,
                    event.getMovieId(),
                    encodedEvent
            );

            log.info("Video encoded event published for movie {}", event.getMovieId());;




        }catch (Exception e){
            log.error("encoded event published to movie{}",event.getMovieId(),e);


            VideoEncodedEvent failureEventEvent = new VideoEncodedEvent(
                    event.getMovieId(),
                    null,
                    null,
                    false,
                    e.getMessage()
            );

            kafkaTemplate.send(VIDEO_ENCODED_TOPIC, event.getMovieId(),failureEventEvent);

        }

        finally {
            // cleanup temp files
            cleanUpTempFiles(jobPtah);
        }



    }

    /**
     * clean up temp file after encodeing
     * @param jobPtah
     */

    private void cleanUpTempFiles(String jobPtah) {
        try{
            Path dirPath=Paths.get(jobPtah);
            if(Files.exists(dirPath)){
                Files.walk(dirPath).sorted(java.util.Comparator.reverseOrder()).map(Path::toFile).forEach(File::delete);

                log.info("temp files deleted successfully {}",jobPtah);
            }
        }catch (IOException e){
            log.warn("failed to clena up temp files{}",e.getMessage());

        }



    }

    /**
     * upload all encoded files from local dir to s3
     *
     */
    private void uploadEncodedFileToS3(String localDir, String s3Prefix) throws IOException {
        File directory=new File(localDir);
        uploadDirectoryToS3(directory,localDir,s3Prefix);


    }

    private void uploadDirectoryToS3(File dir, String baseDir, String s3Prefix) throws IOException {
        for(File file:dir.listFiles()){
            if(file.isDirectory()){
                uploadDirectoryToS3(file,baseDir,s3Prefix);
            }
            else {
                String relativePath=file.getAbsolutePath().substring(baseDir.length()+1).replace("\\","/");

                String s3Key=s3Prefix+relativePath;
                String contentType=file.getName().endsWith(".m3u8")
                        ? "application/x-mpegURL" : "video/MP2T";

                PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                        .bucket(bucketName).
                        key(s3Key)
                        .contentType(contentType)
                        .build();

                s3Client.putObject(putObjectRequest, RequestBody.fromFile(file));
                log.debug("uploaded {} to S3",s3Key);
            }
        }

    }

    /**
     * Generate master hls playlist that references the quality
     * this is the file video player downloads first
     * @param masterPlaylistPath
     */
    private void generateMasterPlaylist(String masterPlaylistPath) throws IOException {

        StringBuilder master = new StringBuilder();

        master.append("#EXTM3U\n");
        master.append("#EXT-X-VERSION:3\n\n");

        int[][] qualities = {
                {1920, 5000, 1080},
                {1280, 2800, 720},
                {854, 1200, 480},
                {640, 800, 360}
        };

        for (int[] q : qualities) {

            int width = q[0];
            int bitrate = q[1];
            int height = q[2];

            master.append("#EXT-X-STREAM-INF:BANDWIDTH=")
                    .append(bitrate * 1000)
                    .append(",RESOLUTION=")
                    .append(width)
                    .append("x")
                    .append(height)
                    .append(",CODECS=\"avc1.42e01e,mp4a.40.2\"\n");

            master.append(height)
                    .append("p/playlist.m3u8\n\n");
        }

        Files.writeString(Paths.get(masterPlaylistPath), master.toString());
    }

    /**
     * Encode video to hls using ffmpeg
     *
     * ffmpeg command creates
     * multiple .ts segment files (10 seconds)
     * -A .m3u8 files for playlist
     * @param localVideoPath
     * @param qualityDir
     * @param width
     * @param height
     * @param bitrate
     */
    private void encodeToHLS(String inputPath, String outputDir, int width, int height, int bitrate) throws IOException , InterruptedException{
        String playlistPath=outputDir+"/playlist.m3u8";
        String segmentPattern=outputDir+"/segment_%03d.ts";

        //FFmpeg command for hls encoding

        List<String> command=Arrays.asList(
                ffmpegPath,
                "-i",inputPath,                    //input file
                "-vf","scale="+width+":"+height,   //scale to resulotion
                "-c:v","libx264",                  // video codec
                "-b:v", bitrate +"k",              // video bitrate
                "-c:a","aac",                       // audio coded
                "-b:a","128k",                     // audio bitrate
                "-hls_time","10",                  //10 seconds segment
                "-hls_list_size","0",               // keep all segment
                "-hls_segment_filename",segmentPattern, // segment naming
                "-f","hls",                           // output formate hls
                playlistPath                          // output playlist
        );

        ProcessBuilder processBuilder = new ProcessBuilder(command);
        processBuilder.redirectErrorStream(true);
        processBuilder.inheritIO();
        Process process = processBuilder.start();

        int exitCode = process.waitFor();
        if (exitCode != 0) {
            throw new RuntimeException("ffmpeg encoding failed with exit code"+exitCode);
        }


    }

    /**
     * down load file from s3 to local path
     * @param videoKey
     * @param localVideoPath
     */

    private void downloadFromS3(String s3key, String localPath) {

        GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                .bucket(bucketName)
                .key(s3key)
                .build();

        s3Client.getObject(getObjectRequest,Paths.get(localPath));

    }




}









