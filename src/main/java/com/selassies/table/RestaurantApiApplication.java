package com.selassies.table;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Entry point of the Selassie's Table reservations API.
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class RestaurantApiApplication {

    /**
     * Starts the API.
     */
    public static void main(String[] args) {
        SpringApplication.run(RestaurantApiApplication.class, args);
    }
}
