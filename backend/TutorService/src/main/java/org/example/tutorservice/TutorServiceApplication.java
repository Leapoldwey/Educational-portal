package org.example.tutorservice;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@SpringBootApplication
public class TutorServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(TutorServiceApplication.class, args);
    }

}
