package org.example.extractaio.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableAsync;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

@Configuration
@EnableAsync // Activamos la capacidad de procesamiento asíncrono en la app
public class AsyncConfig {

    @Value("${task.execution.pool.core-size}")
    private int corePoolSize;

    @Value("${task.execution.pool.max-size}")
    private int maxPoolSize;

    @Value("${task.execution.pool.queue-capacity}")
    private int queueCapacity;

    @Value("${task.execution.pool.thread-name-prefix}")
    private String threadNamePrefix;

    @Bean(name = "taskExecutor")
    public Executor taskExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(corePoolSize);
        executor.setMaxPoolSize(maxPoolSize);
        executor.setQueueCapacity(queueCapacity);
        executor.setThreadNamePrefix(threadNamePrefix);

        // Estrategia de descarte en picos extremos: el hilo que hace la petición ejecuta la tarea si el pool revienta
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());

        executor.initialize();
        return executor;
    }
}