package com.example.jt808;

import com.example.jt808.config.Jt808GatewayProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;

@SpringBootApplication
@EnableConfigurationProperties(Jt808GatewayProperties.class)
public class Jt808GatewayApplication {
    public static void main(String[] args) {
        SpringApplication.run(Jt808GatewayApplication.class, args);
    }
}
