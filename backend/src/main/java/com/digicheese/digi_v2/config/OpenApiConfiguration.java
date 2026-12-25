package com.digicheese.digi_v2.config;

import com.digicheese.digi_v2.dtos.ErrorResponseDTO;
import io.swagger.v3.core.converter.ModelConverters;
import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.customizers.OpenApiCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfiguration {

    private static final String BEARER_SCHEME = "bearerAuth";

    @Bean
    OpenAPI openApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("API Digicheese")
                        .version("2.0")
                        .description("Gestion des cadeaux fidélité de la fromagerie DIGICHEESE"))
                .components(new Components()
                        .addSecuritySchemes(
                                BEARER_SCHEME,
                                new SecurityScheme()
                                        .type(SecurityScheme.Type.HTTP)
                                        .scheme("bearer")
                                        .bearerFormat("JWT")))
                .addSecurityItem(new SecurityRequirement().addList(BEARER_SCHEME));
    }

    // Every error has the same body: the documentation of the controllers only gives its code and its reason
    @Bean
    OpenApiCustomizer errorResponses() {
        Content errorContent = new Content()
                .addMediaType(
                        "*/*", new MediaType().schema(new Schema<>().$ref(ErrorResponseDTO.class.getSimpleName())));
        return openApi -> {
            ModelConverters.getInstance(true).read(ErrorResponseDTO.class).forEach(openApi.getComponents()::addSchemas);
            openApi.getPaths().values().stream()
                    .flatMap(path -> path.readOperations().stream())
                    .flatMap(operation -> operation.getResponses().entrySet().stream())
                    .filter(response -> response.getKey().compareTo("400") >= 0)
                    .forEach(response -> response.getValue().setContent(errorContent));
        };
    }
}
