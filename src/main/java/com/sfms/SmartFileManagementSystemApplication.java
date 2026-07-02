package com.sfms;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class SmartFileManagementSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(SmartFileManagementSystemApplication.class, args);
    }

}
