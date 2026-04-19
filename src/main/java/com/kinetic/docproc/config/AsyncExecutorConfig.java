package com.kinetic.docproc.config;

import java.util.concurrent.Executor;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

@Configuration
@EnableConfigurationProperties(DocProcProperties.class)
public class AsyncExecutorConfig {

    @Bean(name = "docProcExecutor")
    public Executor docProcExecutor(DocProcProperties props) {
        DocProcProperties.Executor e = props.getExecutor();
        ThreadPoolTaskExecutor ex = new ThreadPoolTaskExecutor();
        ex.setThreadNamePrefix("docproc-");
        ex.setCorePoolSize(e.getCorePoolSize());
        ex.setMaxPoolSize(e.getMaxPoolSize());
        ex.setQueueCapacity(e.getQueueCapacity());
        ex.setRejectedExecutionHandler(
                (r, exec) -> {
                    throw new IllegalStateException(
                            "Processing queue is full; try again later.");
                });
        ex.initialize();
        return ex;
    }
}
