package com.releaseguard.evaluation;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.cloud.openfeign.EnableFeignClients;
@SpringBootApplication @EnableScheduling @EnableFeignClients
public class EvaluationServiceApplication {
    public static void main(String[] args) { SpringApplication.run(EvaluationServiceApplication.class,args); }
}
