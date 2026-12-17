package com.funagent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.data.jpa.repository.config.EnableJpaAuditing;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

@SpringBootApplication
@EnableJpaAuditing
@EnableJpaRepositories(basePackages = "com.funagent.repository")
public class FunAgentApplication {

    public static void main(String[] args) {
        ensureLogDirectoryExists();
        SpringApplication.run(FunAgentApplication.class, args);
    }

    /** 在 Logback 写入前创建日志目录，避免 FileAppender 因父目录不存在而无法创建日志文件 */
    private static void ensureLogDirectoryExists() {
        String path = System.getenv("APP_LOGGING_PATH");
        if (path == null || path.isEmpty()) {
            path = "logs";
        }
        Path dir = Paths.get(path);
        if (!Files.isDirectory(dir)) {
            try {
                Files.createDirectories(dir);
            } catch (Exception e) {
                System.err.println("Failed to create log directory: " + dir + " - " + e.getMessage());
            }
        }
    }
}
