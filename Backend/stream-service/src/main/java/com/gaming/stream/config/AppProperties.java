package com.gaming.stream.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;

@ConfigurationProperties(prefix = "app")
public record AppProperties(String twitchParent, List<String> allowedOrigins, boolean debugQueue) {
}
