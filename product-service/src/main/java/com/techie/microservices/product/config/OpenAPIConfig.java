package com.techie.microservices.product.config;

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
    public OpenAPI productServiceAPI() {
        return new OpenAPI()
                .servers(List.of(new Server().url("/").description("API Gateway / Current Server")))
                .info(new Info().title("Product Service API (Danh mục & Đánh giá)")
                        .description("REST API quản lý điện thoại, tìm kiếm/lọc cấu hình và đánh giá sao khách hàng")
                        .version("v2.0.0")
                        .license(new License().name("Apache 2.0")))
                .externalDocs(new ExternalDocumentation()
                        .description("Northstar Phone Shop Documentation")
                        .url("http://localhost:4200"));
    }
}
