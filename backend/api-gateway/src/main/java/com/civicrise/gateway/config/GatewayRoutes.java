package com.civicrise.gateway.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.web.servlet.function.RequestPredicates.path;

@Configuration
public class GatewayRoutes {

    @Bean
    public RouterFunction<ServerResponse> loginServiceRoute(
            @Value("${civicrise.services.login-uri}") String serviceUri) {
        return route("login-service")
                .route(path("/api/auth/**"), http())
                .before(uri(serviceUri))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> reportServiceRoute(
            @Value("${civicrise.services.report-uri}") String serviceUri) {
        return route("report-service")
                .route(path("/api/reports/**"), http())
                .before(uri(serviceUri))
                .build();
    }

    @Bean
    public RouterFunction<ServerResponse> notificationServiceRoute(
            @Value("${civicrise.services.notification-uri}") String serviceUri) {
        return route("notification-service")
                .route(path("/api/notifications/**"), http())
                .before(uri(serviceUri))
                .build();
    }
}
