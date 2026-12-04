package com.collegeerp.config;

import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.utility.DockerImageName;
import org.testcontainers.utility.MountableFile;

import java.nio.file.Files;
import java.nio.file.Path;

@SpringBootTest
@AutoConfigureMockMvc
public abstract class AbstractIntegrationTest {

    protected static final PostgreSQLContainer<?> POSTGRES = new PostgreSQLContainer<>("postgres:16-alpine")
            .withDatabaseName("college_erp")
            .withUsername("erp_admin")
            .withPassword("erp_admin_dev_pass")
            .withCopyFileToContainer(
                    MountableFile.forHostPath(resolveInitRolesPath()),
                    "/docker-entrypoint-initdb.d/01-init-roles.sql");

    protected static final GenericContainer<?> REDIS = new GenericContainer<>(DockerImageName.parse("redis:7-alpine"))
            .withExposedPorts(6379);

    static {
        POSTGRES.start();
        REDIS.start();
    }

    @DynamicPropertySource
    static void registerDynamicProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
        registry.add("spring.datasource.username", () -> "erp_app");
        registry.add("spring.datasource.password", () -> "erp_app_dev_pass");
        registry.add("spring.flyway.url", POSTGRES::getJdbcUrl);
        registry.add("spring.flyway.user", () -> "erp_migrator");
        registry.add("spring.flyway.password", () -> "erp_migrator_dev_pass");
        registry.add("spring.data.redis.host", REDIS::getHost);
        registry.add("spring.data.redis.port", () -> REDIS.getMappedPort(6379));
    }

    private static Path resolveInitRolesPath() {
        Path fromBackend = Path.of("../infra/postgres/init-roles.sql").toAbsolutePath().normalize();
        if (Files.exists(fromBackend)) {
            return fromBackend;
        }
        Path fromRoot = Path.of("infra/postgres/init-roles.sql").toAbsolutePath().normalize();
        if (Files.exists(fromRoot)) {
            return fromRoot;
        }
        throw new IllegalStateException("Could not locate infra/postgres/init-roles.sql");
    }
}