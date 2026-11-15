package com.pranav.erdb;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

@SpringBootApplication(exclude = {UserDetailsServiceAutoConfiguration.class})
public class ErDbApplication {

    public static void main(String[] args) {
        SpringApplication.run(ErDbApplication.class, args);
    }

}
