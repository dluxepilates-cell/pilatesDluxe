package com.pilatesdluxe;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;
import org.springframework.scheduling.annotation.EnableScheduling;

import java.util.TimeZone;

// CHANGE: entry point replaces the mock-only frontend demo; @EnableScheduling powers the credit-expiry sweep
@SpringBootApplication
@ConfigurationPropertiesScan
@EnableScheduling
public class PilatesDluxeApplication {

    public static void main(String[] args) {
        // CHANGE: pin JVM clock to IST so booking dates/expiry behave correctly on UTC cloud hosts (Render)
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Kolkata"));
        SpringApplication.run(PilatesDluxeApplication.class, args);
    }
}
