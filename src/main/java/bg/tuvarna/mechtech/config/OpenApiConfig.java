package bg.tuvarna.mechtech.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** API документация - Swagger UI на /swagger-ui.html, OpenAPI JSON на /v3/api-docs. */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI mechTechOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("MechTech - Автосервиз API")
                        .version("1.0")
                        .description("""
                                REST API на информационната система за автосервиз.
                                Автентикация: HTTP Basic с потребителско име и парола от системата
                                (бутон Authorize горе вдясно). Достъпът до всеки метод зависи от ролята:
                                ADMIN, RECEPTIONIST или MECHANIC."""))
                .components(new Components().addSecuritySchemes("basicAuth",
                        new SecurityScheme().type(SecurityScheme.Type.HTTP).scheme("basic")))
                .addSecurityItem(new SecurityRequirement().addList("basicAuth"));
    }
}
