package com.releaseguard.release;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
@org.springframework.scheduling.annotation.EnableScheduling
@SpringBootApplication
@EnableFeignClients
public class ReleaseServiceApplication {
    public static void main(String[] args) { SpringApplication.run(ReleaseServiceApplication.class, args); }
}
