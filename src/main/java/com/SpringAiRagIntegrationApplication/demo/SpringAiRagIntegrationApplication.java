package com.SpringAiRagIntegrationApplication.demo;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication(
		exclude = {
				org.springframework.ai.model.openai.autoconfigure.OpenAiEmbeddingAutoConfiguration.class
		}
)
public class SpringAiRagIntegrationApplication {

	public static void main(String[] args) {
		SpringApplication.run(SpringAiRagIntegrationApplication.class, args);
	}

}
