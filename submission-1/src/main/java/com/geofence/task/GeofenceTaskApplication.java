package com.geofence.task;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@ComponentScan(basePackages = {
        "com.geofence.task",
        "location",
        "model",
        "service",
        "redis",
        "util"
})
@EnableScheduling
public class GeofenceTaskApplication {
    public static void main(String[] args) {
        SpringApplication.run(GeofenceTaskApplication.class, args);
    }
}
