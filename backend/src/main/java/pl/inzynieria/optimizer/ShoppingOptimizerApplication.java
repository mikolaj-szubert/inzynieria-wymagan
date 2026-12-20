package pl.inzynieria.optimizer;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;

@SpringBootApplication
public class ShoppingOptimizerApplication {
    public static void main(String[] args) throws IOException {
        Path workingDirectory = Path.of("").toAbsolutePath().normalize();
        Path projectRoot = Files.isDirectory(workingDirectory.resolve("backend"))
                ? workingDirectory
                : "backend".equals(String.valueOf(workingDirectory.getFileName()))
                        ? workingDirectory.getParent()
                        : workingDirectory;
        Path databaseFile = projectRoot.resolve("data/shopping-optimizer");
        Files.createDirectories(databaseFile.getParent());

        SpringApplication application = new SpringApplication(ShoppingOptimizerApplication.class);
        application.setDefaultProperties(Map.of("spring.datasource.url",
                "jdbc:h2:file:" + databaseFile + ";DB_CLOSE_ON_EXIT=FALSE"));
        application.run(args);
    }
}