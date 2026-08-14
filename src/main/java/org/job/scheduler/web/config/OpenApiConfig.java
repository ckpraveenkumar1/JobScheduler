package org.job.scheduler.web.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Registers global OpenAPI / Swagger metadata for the Job Scheduler API.
 * The Swagger UI is available at /swagger-ui.html and the raw spec at /v3/api-docs.
 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI jobSchedulerOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("Job Scheduler API")
                        .description(
                                "REST API for managing scheduled jobs and inspecting their execution history. "
                                + "Jobs are triggered on a cron schedule and their run results (SUCCESS / FAILED) "
                                + "are persisted for audit purposes.")
                        .version("1.0.0")
                        .contact(new Contact()
                                .name("Job Scheduler Team")
                                .email("scheduler@example.com")));
    }
}
