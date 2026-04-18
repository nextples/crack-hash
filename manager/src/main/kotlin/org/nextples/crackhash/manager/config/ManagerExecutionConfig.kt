package org.nextples.crackhash.manager.config

import org.nextples.crackhash.manager.constant.ManagerConstants.EXECUTOR_THREAD_PREFIX
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.scheduling.annotation.EnableScheduling
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor
import java.util.concurrent.Executor

@Configuration
@EnableScheduling
@EnableConfigurationProperties(ManagerProperties::class)
class ManagerExecutionConfig {
    @Bean
    fun crackHashExecutor(): Executor {
        val threadCount = maxOf(2, Runtime.getRuntime().availableProcessors())
        return ThreadPoolTaskExecutor().apply {
            setThreadNamePrefix(EXECUTOR_THREAD_PREFIX)
            corePoolSize = threadCount - 1
            maxPoolSize = maxOf(threadCount, 16)
            queueCapacity = 1024
            initialize()
        }
    }
}
