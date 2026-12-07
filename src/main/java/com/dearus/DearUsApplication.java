package com.dearus;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class DearUsApplication {
    public static void main(String[] args) {
        SpringApplication.run(DearUsApplication.class, args);
    }
}
