package com.lumi.assistant;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * LUMI — Your Intelligent Multi-Service Assistant.
 *
 * <p>Phase 1 entry point. Business modules (auth, services, tickets, chat, admin)
 * are added in later phases.</p>
 */
@SpringBootApplication
public class LumiApplication {

    public static void main(String[] args) {
        SpringApplication.run(LumiApplication.class, args);
    }
}
