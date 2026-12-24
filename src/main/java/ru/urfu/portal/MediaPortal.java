package ru.urfu.portal;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;

@EnableCaching
@SpringBootApplication
public class MediaPortal {
    public static void main(String[] args) {
        SpringApplication.run(MediaPortal.class, args);
    }
}
