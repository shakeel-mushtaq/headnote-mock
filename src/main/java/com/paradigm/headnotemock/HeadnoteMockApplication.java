package com.paradigm.headnotemock;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.builder.SpringApplicationBuilder;
import org.springframework.boot.web.servlet.support.SpringBootServletInitializer;

@SpringBootApplication
public class HeadnoteMockApplication extends SpringBootServletInitializer {

    @Override
    protected SpringApplicationBuilder configure(SpringApplicationBuilder application) {
        return application.sources(HeadnoteMockApplication.class);
    }

    public static void main(String[] args) {
        SpringApplication.run(HeadnoteMockApplication.class, args);
    }
}
