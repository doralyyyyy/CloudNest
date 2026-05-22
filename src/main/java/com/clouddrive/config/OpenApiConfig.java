package com.clouddrive.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

	@Bean
	public OpenAPI cloudDriveOpenApi() {
		String schemeName = "BearerAuth";
		return new OpenAPI()
			.info(new Info().title("CloudDrive API").version("v1").description("Distributed net disk backend API"))
			.addSecurityItem(new SecurityRequirement().addList(schemeName))
			.components(new Components().addSecuritySchemes(schemeName, new SecurityScheme()
				.name("Authorization")
				.type(SecurityScheme.Type.HTTP)
				.scheme("bearer")
				.bearerFormat("JWT")));
	}
}
