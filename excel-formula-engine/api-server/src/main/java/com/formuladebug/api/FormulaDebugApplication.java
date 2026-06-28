package com.formuladebug.api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(scanBasePackages = "com.formuladebug")
public class FormulaDebugApplication {
    public static void main(String[] args) {
        SpringApplication.run(FormulaDebugApplication.class, args);
    }
}
