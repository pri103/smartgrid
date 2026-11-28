package com.example.demo.config;

import org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.filter.LoadBalancerFilterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions;
import org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.function.RequestPredicates;
import org.springframework.web.servlet.function.RouterFunction;
import org.springframework.web.servlet.function.ServerResponse;

@Configuration
public class GatewayConfig {

    @Bean
    public RouterFunction<ServerResponse> gatewayRoutes() {
        return GatewayRouterFunctions.route("auth_route")
                .route(RequestPredicates.path("/auth/**"), HandlerFunctions.http())
                .filter(LoadBalancerFilterFunctions.lb("AUTH-SERVICE"))
                .build()
            .and(GatewayRouterFunctions.route("meter_route")
                .route(RequestPredicates.path("/meters/**"), HandlerFunctions.http())
                .filter(LoadBalancerFilterFunctions.lb("METER-SERVICE"))
                .build())
            .and(GatewayRouterFunctions.route("usage_route")
                .route(RequestPredicates.path("/usage/**"), HandlerFunctions.http())
                .filter(LoadBalancerFilterFunctions.lb("USAGE-SERVICE"))
                .build())
            .and(GatewayRouterFunctions.route("alert_route")
                .route(RequestPredicates.path("/alerts/**"), HandlerFunctions.http())
                .filter(LoadBalancerFilterFunctions.lb("ALERT-SERVICE"))
                .build())
            .and(GatewayRouterFunctions.route("auth_docs_route")
                .route(RequestPredicates.path("/v3/api-docs/auth"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.setPath("/v3/api-docs"))
                .filter(LoadBalancerFilterFunctions.lb("AUTH-SERVICE"))
                .build())
            .and(GatewayRouterFunctions.route("meter_docs_route")
                .route(RequestPredicates.path("/v3/api-docs/meters"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.setPath("/v3/api-docs"))
                .filter(LoadBalancerFilterFunctions.lb("METER-SERVICE"))
                .build())
            .and(GatewayRouterFunctions.route("usage_docs_route")
                .route(RequestPredicates.path("/v3/api-docs/usage"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.setPath("/v3/api-docs"))
                .filter(LoadBalancerFilterFunctions.lb("USAGE-SERVICE"))
                .build())
            .and(GatewayRouterFunctions.route("alert_docs_route")
                .route(RequestPredicates.path("/v3/api-docs/alerts"), HandlerFunctions.http())
                .before(BeforeFilterFunctions.setPath("/v3/api-docs"))
                .filter(LoadBalancerFilterFunctions.lb("ALERT-SERVICE"))
                .build());
    }
}
