package org.nextples.crackhash.worker.config

import org.nextples.crackhash.worker.constant.WorkerConstants.EXECUTOR_THREAD_PREFIX
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.web.client.RestTemplateBuilder
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import org.springframework.web.client.RestTemplate
import java.time.Duration
import java.util.concurrent.Executor

@Configuration
@EnableConfigurationProperties(WorkerProperties::class)
class WorkerConfig {
    @Bean
    fun workerTaskExecutor(properties: WorkerProperties): Executor =
        ThreadPoolTaskExecutor().apply {
            setThreadNamePrefix(EXECUTOR_THREAD_PREFIX)
            corePoolSize = maxOf(2, properties.poolSize)
            maxPoolSize = maxOf(4, properties.poolSize + 4)
            queueCapacity = 10000
            initialize()
        }

    @Bean
    fun managerCallbackRestTemplate(
        builder: RestTemplateBuilder,
        properties: WorkerProperties,
    ): RestTemplate {
        val timeout = Duration.ofMillis(properties.managerCallbackTimeoutMs)
        return builder
            .connectTimeout(timeout)
            .readTimeout(timeout)
            .build()
    }
}
