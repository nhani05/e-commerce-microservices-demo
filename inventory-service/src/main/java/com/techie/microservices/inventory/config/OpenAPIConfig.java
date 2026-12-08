package com.techie.microservices.inventory.config;

import io.swagger.v3.oas.models.ExternalDocumentation;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import io.swagger.v3.oas.models.servers.Server;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.List;

@Configuration
public class OpenAPIConfig {

    @Bean
    public OpenAPI inventoryServiceAPI() {
        return new OpenAPI()
                .servers(List.of(new Server().url("/").description("API Gateway / Current Server")))
                .info(new Info().title("Inventory Service API (Quản lý Tồn kho)")
                        .description("REST API kiểm tra tồn kho, truy vấn theo lô, cập nhật kho Admin, trừ kho và hoàn kho")
                        .version("v2.0.0")
                        .license(new License().name("Apache 2.0")))
                .externalDocs(new ExternalDocumentation()
                        .description("Northstar Phone Shop Documentation")
                        .url("http://localhost:4200"));
    }
}
