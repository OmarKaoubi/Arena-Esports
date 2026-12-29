package tn.gaming.store_inventory_service.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {
    @Bean
    public OpenAPI storeOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Store & Inventory Service API")
                .description("Catalogue du store, achats et inventaire des joueurs")
                .version("1.0"));
    }
}
