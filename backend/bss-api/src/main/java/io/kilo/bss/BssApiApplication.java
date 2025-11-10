package io.kilo.bss;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class BssApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(BssApiApplication.class, args);
    }

    @Bean
    public static ObjectMapper objectMapper() {
        return new ObjectMapper();
    }
}