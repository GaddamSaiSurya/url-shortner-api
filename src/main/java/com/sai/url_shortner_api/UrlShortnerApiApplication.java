package com.sai.url_shortner_api;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@EnableAsync
public class UrlShortnerApiApplication {

	public static void main(String[] args) {
		SpringApplication.run(UrlShortnerApiApplication.class, args);
	}

}
