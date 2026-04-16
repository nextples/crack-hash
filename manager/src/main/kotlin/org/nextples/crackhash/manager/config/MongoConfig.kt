package org.nextples.crackhash.manager.config

import com.mongodb.ReadPreference
import com.mongodb.WriteConcern
import org.springframework.context.annotation.Bean
import org.springframework.context.annotation.Configuration
import org.springframework.data.mongodb.MongoDatabaseFactory
import org.springframework.data.mongodb.core.MongoTemplate
import org.springframework.data.mongodb.core.convert.MappingMongoConverter
import java.util.concurrent.TimeUnit

@Configuration
class MongoConfig {
    @Bean
    fun mongoTemplate(
        databaseFactory: MongoDatabaseFactory,
        converter: MappingMongoConverter,
        properties: ManagerProperties,
    ): MongoTemplate =
        MongoTemplate(databaseFactory, converter).apply {
            setWriteConcern(
                WriteConcern.MAJORITY
                    .withJournal(true)
                    .withWTimeout(properties.mongodb.replicationTimeoutMs, TimeUnit.MILLISECONDS),
            )
            setReadPreference(ReadPreference.primary())
        }
}
