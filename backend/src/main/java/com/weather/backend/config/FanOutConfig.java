package com.weather.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.util.concurrent.Executor;
import java.util.concurrent.Executors;

/**
 * The executor backing the favourites dashboard fan-out. A virtual-thread-per-task executor: the
 * work is blocking HTTP to Open-Meteo, which virtual threads carry cheaply, so a handful of
 * favourites fetch concurrently without a tuned thread pool. The bean name matches the injection
 * point ({@code fanOutExecutor}) so it is chosen over any framework-provided task executor.
 *
 * <p>This is the seam a concurrency cap would slot into if favourite lists ever grow large.
 */
@Configuration
public class FanOutConfig {

    @Bean
    public Executor fanOutExecutor() {
        return Executors.newVirtualThreadPerTaskExecutor();
    }
}
