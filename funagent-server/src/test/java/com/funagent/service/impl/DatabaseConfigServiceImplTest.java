package com.funagent.service.impl;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.funagent.dto.result.adminsettings.DatabaseConfigResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.env.Environment;

@ExtendWith(MockitoExtension.class)
class DatabaseConfigServiceImplTest {

    @Mock
    private Environment environment;

    private DatabaseConfigServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new DatabaseConfigServiceImpl(environment);
    }

    @Test
    void getDatabaseConfig_whenNoProperties_returnsResultWithNullsAndFalsePasswordConfigured() {
        when(environment.getProperty("db.host")).thenReturn(null);
        when(environment.getProperty("db.port")).thenReturn(null);
        when(environment.getProperty("db.name")).thenReturn(null);
        when(environment.getProperty("db.username")).thenReturn(null);
        when(environment.getProperty("db.password")).thenReturn(null);

        DatabaseConfigResult result = service.getDatabaseConfig();

        assertThat(result).isNotNull();
        assertThat(result.getHost()).isNull();
        assertThat(result.getPort()).isNull();
        assertThat(result.getDatabaseName()).isNull();
        assertThat(result.getUsername()).isNull();
        assertThat(result.getPasswordConfigured()).isFalse();
    }

    @Test
    void getDatabaseConfig_whenPropertiesSet_returnsMappedResult() {
        when(environment.getProperty("db.host")).thenReturn("localhost");
        when(environment.getProperty("db.port")).thenReturn("3306");
        when(environment.getProperty("db.name")).thenReturn("funagent");
        when(environment.getProperty("db.username")).thenReturn("root");
        when(environment.getProperty("db.password")).thenReturn("secret");

        DatabaseConfigResult result = service.getDatabaseConfig();

        assertThat(result.getHost()).isEqualTo("localhost");
        assertThat(result.getPort()).isEqualTo(3306);
        assertThat(result.getDatabaseName()).isEqualTo("funagent");
        assertThat(result.getUsername()).isEqualTo("root");
        assertThat(result.getPasswordConfigured()).isTrue();
    }
}
