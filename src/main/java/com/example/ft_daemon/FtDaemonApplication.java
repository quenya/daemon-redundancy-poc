package com.example.ft_daemon;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FtDaemonApplication {

	public static void main(String[] args) {
		SpringApplication.run(FtDaemonApplication.class, args);
	}

}
