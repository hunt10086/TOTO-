package com.day;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.session.data.redis.config.annotation.web.http.EnableRedisHttpSession;

@SpringBootApplication
@EnableAsync
@MapperScan("com.day.mapper")
@EnableRedisHttpSession
public class SmartGalleryBackendApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartGalleryBackendApplication.class, args);
    }

}
