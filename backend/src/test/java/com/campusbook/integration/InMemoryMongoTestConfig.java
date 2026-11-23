package com.campusbook.integration;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import de.bwaldvogel.mongo.MongoServer;
import de.bwaldvogel.mongo.backend.memory.MemoryBackend;
import jakarta.annotation.PreDestroy;
import java.net.InetSocketAddress;
import org.springframework.boot.actuate.health.Health;
import org.springframework.boot.actuate.health.HealthIndicator;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.data.mongodb.MongoDatabaseFactory;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.SimpleMongoClientDatabaseFactory;

@TestConfiguration
public class InMemoryMongoTestConfig {

    private MongoServer mongoServer;

    @Bean
    @Primary
    public MongoClient mongoClient() {
        mongoServer = new MongoServer(new MemoryBackend());
        InetSocketAddress address = mongoServer.bind();
        String uri = "mongodb://" + address.getHostString() + ":" + address.getPort() + "/campusbook_test";
        return MongoClients.create(uri);
    }

    @Bean
    @Primary
    public MongoDatabaseFactory mongoDatabaseFactory(MongoClient mongoClient) {
        return new SimpleMongoClientDatabaseFactory(mongoClient, "campusbook_test");
    }

    @Bean(name = "mongoHealthIndicator")
    @Primary
    public HealthIndicator mongoHealthIndicator(MongoTemplate mongoTemplate) {
        return () -> {
            mongoTemplate.executeCommand("{ ping: 1 }");
            return Health.up().build();
        };
    }

    @PreDestroy
    public void shutdown() {
        if (mongoServer != null) {
            mongoServer.shutdownNow();
        }
    }
}
