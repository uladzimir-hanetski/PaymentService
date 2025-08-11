package org.example.paymentservice.config;

import java.util.List;
import liquibase.changelog.ChangeSet;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Value;
import liquibase.Contexts;
import liquibase.Liquibase;
import liquibase.database.Database;
import liquibase.database.DatabaseFactory;
import liquibase.resource.ClassLoaderResourceAccessor;
import org.springframework.stereotype.Component;

@Component
public class LiquibaseConfig implements InitializingBean {
    @Value("${spring.data.mongodb.uri}")
    private String mongoUri;

    @Value("${spring.liquibase.change-log}")
    private String changeLogPath;

    @Override
    public void afterPropertiesSet() throws Exception {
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
