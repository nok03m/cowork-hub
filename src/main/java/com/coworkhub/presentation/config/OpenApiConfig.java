package com.coworkhub.presentation.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.media.Content;
import io.swagger.v3.oas.models.media.MediaType;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.responses.ApiResponse;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springdoc.core.models.GroupedOpenApi;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    public static final String SECURITY_SCHEME = "bearerAuth";

    @Bean
    public OpenAPI openAPI() {
        var errorSchema = new Schema<>().addProperties("error", new Schema<>().type("string"))
                .addProperties("codigo", new Schema<>().type("string"))
                .addProperties("timestamp", new Schema<>().type("string"));
        var errorContent = new Content().addMediaType("application/json", new MediaType().schema(errorSchema));
        return new OpenAPI()
                .info(new io.swagger.v3.oas.models.info.Info()
                        .title("CoWorkHub API")
                        .description("Coworking network management: locations, rooms, members, plans and bookings.")
                        .version("1.0.0"))
                .components(new Components()
                        .addSecuritySchemes(SECURITY_SCHEME, new SecurityScheme()
                                .type(SecurityScheme.Type.HTTP)
                                .scheme("bearer")
                                .bearerFormat("JWT")
                                .description("JWT obtained from POST /auth/login"))
                        .addResponses("BadRequest", new ApiResponse().description("Validation error").content(errorContent))
                        .addResponses("Unauthorized", new ApiResponse().description("Missing, invalid or expired token").content(errorContent))
                        .addResponses("Forbidden", new ApiResponse().description("Insufficient permissions").content(errorContent))
                        .addResponses("NotFound", new ApiResponse().description("Resource not found").content(errorContent))
                        .addResponses("Conflict", new ApiResponse().description("Business rule violation (RN-xx)").content(errorContent)))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME));
    }

    @Bean
    public OperationCustomizer globalErrorResponses() {
        return (operation, handlerMethod) -> {
            io.swagger.v3.oas.models.responses.ApiResponses responses = operation.getResponses() == null
                    ? new io.swagger.v3.oas.models.responses.ApiResponses()
                    : operation.getResponses();
            responses.addApiResponse("400", responsesRef("BadRequest"));
            responses.addApiResponse("401", responsesRef("Unauthorized"));
            responses.addApiResponse("403", responsesRef("Forbidden"));
            responses.addApiResponse("404", responsesRef("NotFound"));
            responses.addApiResponse("409", responsesRef("Conflict"));
            operation.setResponses(responses);
            return operation;
        };
    }

    private ApiResponse responsesRef(String name) {
        return new ApiResponse().$ref("#/components/responses/" + name);
    }

    @Bean
    public GroupedOpenApi authGroup() {
        return GroupedOpenApi.builder().group("auth").pathsToMatch("/auth/**").build();
    }

    @Bean
    public GroupedOpenApi catalogsGroup() {
        return GroupedOpenApi.builder().group("catalogs")
                .pathsToMatch("/api/sedes/**", "/api/salas/**", "/api/equipamientos/**",
                        "/api/servicios-adicionales/**", "/api/planes/**")
                .build();
    }

    @Bean
    public GroupedOpenApi membersGroup() {
        return GroupedOpenApi.builder().group("members").pathsToMatch("/api/miembros/**").build();
    }

    @Bean
    public GroupedOpenApi bookingsGroup() {
        return GroupedOpenApi.builder().group("bookings")
                .pathsToMatch("/api/reservas/**", "/api/disponibilidad").build();
    }

    @Bean
    public GroupedOpenApi platformGroup() {
        return GroupedOpenApi.builder().group("platform").pathsToMatch("/actuator/**").build();
    }
}
