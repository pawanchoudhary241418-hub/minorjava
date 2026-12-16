package com.udyamsetu;

import com.udyamsetu.config.UdyamProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(UdyamProperties.class)
public class UdyamSetuApplication {

    public static void main(String[] args) {
        SpringApplication.run(UdyamSetuApplication.class, args);
    }
}
