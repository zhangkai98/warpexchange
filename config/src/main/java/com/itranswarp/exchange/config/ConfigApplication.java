package com.itranswarp.exchange.config;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.config.server.EnableConfigServer;

/**
 * Spring configuration server. This project is only used to serve configuration files.
 * 
 * NOTE the default port of configuration server is 8888
 */
@EnableConfigServer
@SpringBootApplication
public class ConfigApplication {
	
	public static void main(String[] args) {
		SpringApplication.run(ConfigApplication.class, args);
	}
}
