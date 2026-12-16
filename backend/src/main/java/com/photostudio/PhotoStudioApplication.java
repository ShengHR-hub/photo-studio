package com.photostudio;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.photostudio.mapper")
public class PhotoStudioApplication {

    public static void main(String[] args) {
        SpringApplication.run(PhotoStudioApplication.class, args);
    }
}
