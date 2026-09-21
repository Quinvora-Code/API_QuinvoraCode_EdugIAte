package com.quinvoracode.iecmcr;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class IecmcrApplication {

    public static void main(String[] args) {
        SpringApplication.run(IecmcrApplication.class, args);
    }

}
