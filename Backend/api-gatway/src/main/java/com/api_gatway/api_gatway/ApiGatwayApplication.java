package com.api_gatway.api_gatway;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.gateway.filter.ratelimit.KeyResolver;
import org.springframework.context.annotation.Bean;
import reactor.core.publisher.Mono;

@SpringBootApplication
public class ApiGatwayApplication {

	public static void main(String[] args) {
		SpringApplication.run(ApiGatwayApplication.class, args);
	}

	@Bean
	public KeyResolver ipKeyResolver() {
		return exchange -> {
			if (exchange.getRequest().getRemoteAddress() != null
					&& exchange.getRequest().getRemoteAddress().getAddress() != null) {
				return Mono.just(exchange.getRequest().getRemoteAddress().getAddress().getHostAddress());
			}
			return Mono.just("anonymous-client");
		};
	}
}