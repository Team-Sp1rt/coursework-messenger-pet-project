package messenger.backend.repositories;

import com.github.springtestdbunit.bean.DatabaseConfigBean;
import com.github.springtestdbunit.bean.DatabaseDataSourceConnectionFactoryBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import javax.sql.DataSource;

@Configuration
public class DbUnitTestConfig {

    @Bean
    public DatabaseConfigBean dbUnitDatabaseConfig() {
        DatabaseConfigBean config = new DatabaseConfigBean();
        config.setAllowEmptyFields(true);
        return config;
    }

    @Bean
    public DatabaseDataSourceConnectionFactoryBean dbUnitDatabaseConnection(
            DataSource dataSource,
            DatabaseConfigBean dbUnitDatabaseConfig) {

        DatabaseDataSourceConnectionFactoryBean factory =
                new DatabaseDataSourceConnectionFactoryBean();

        factory.setDataSource(dataSource);
        factory.setDatabaseConfig(dbUnitDatabaseConfig);

        return factory;
    }
}