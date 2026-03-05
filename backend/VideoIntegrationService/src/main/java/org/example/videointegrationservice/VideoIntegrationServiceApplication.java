package org.example.videointegrationservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class VideoIntegrationServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(VideoIntegrationServiceApplication.class, args);
    }

}
