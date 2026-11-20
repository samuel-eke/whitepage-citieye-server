package com.goldbyte.citieye_server;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.annotation.EnableScheduling;
import com.ngrok.Session;
import java.net.URL;

@EnableAsync
@EnableScheduling
@SpringBootApplication
public class CitieyeServerApplication {

    public static void main(String[] args) {
        SpringApplication.run(CitieyeServerApplication.class, args);
    }

    @Bean
    public ObjectMapper objectMapper() {
        return new ObjectMapper();
    }

    void connectNgrok() throws Exception {
        try (var session = Session.withAuthtokenFromEnv().connect()) {
            var forwarder = session.httpEndpoint()
                    .domain("strongbox-enunciate-enticing.ngrok-free.dev")
                    .forward(new URL("http://localhost:8080"));
            System.out.println("Available at: " + forwarder.getUrl());
        }
    }
}

// TODO: change the citizen code to another prefix. get flyway plugin, so as to allow change to earlier script