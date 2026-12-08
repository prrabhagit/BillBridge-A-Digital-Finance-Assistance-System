package com.BillBridge.validation;


import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

// No in-memory default user: authentication is entirely JWT-based.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
@ConfigurationPropertiesScan
public class BillBridgeApplication {
    public static void main(String[] args) {
        SpringApplication.run(BillBridgeApplication.class, args);
    }
}
