package org.example.paymentservice.config;

import java.util.List;
import jakarta.annotation.PostConstruct;
import liquibase.changelog.ChangeSet;
import liquibase.exception.LiquibaseException;
import org.springframework.beans.factory.annotation.Value;
import liquibase.Contexts;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.springframework.stereotype.Component;

@Component
public class LiquibaseConfig {
    @Value("${spring.data.mongodb.uri}")
    private String mongoUri;

    @Value("${spring.liquibase.change-log}")
    private String changeLogPath;

    @PostConstruct
    public void init() throws LiquibaseException {
        try (Database database = DatabaseFactory.getInstance().openDatabase(
                mongoUri + "?liquibase=true", null, null, null, null, null)) {

            Liquibase liquibase = new Liquibase(changeLogPath.replace("classpath:", ""),
                    new ClassLoaderResourceAccessor(), database);

            List<ChangeSet> changeSetsList = liquibase.listUnrunChangeSets(null, null);
            if (!changeSetsList.isEmpty()) {
                liquibase.update(new Contexts());
            }
        }
    }
}
