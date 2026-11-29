package com.offertrust;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;

@SpringBootApplication
@EnableJpaAuditing
public class OfferTrustApplication {

    public static void main(String[] args) {
        SpringApplication.run(OfferTrustApplication.class, args);
    }
}
