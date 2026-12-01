
package cl.legga.bff.config;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

@Configuration
public class AuditoriaDataSourceConfig {

    @Value("${spring.datasource.auditoria.url:}")
    private String url;

    @Value("${spring.datasource.auditoria.username:}")
    private String username;

    @Value("${spring.datasource.auditoria.password:}")
    private String password;

    @Value("${spring.datasource.auditoria.driver-class-name:org.postgresql.Driver}")
    private String driverClassName;

    @Bean(name = "auditoriaDataSource")
    public DataSource auditoriaDataSource() {

        DriverManagerDataSource dataSource = new DriverManagerDataSource();

        dataSource.setDriverClassName(driverClassName);
        dataSource.setUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);

        return dataSource;
    }

    @Bean(name = "auditoriaJdbcTemplate")
    public JdbcTemplate auditoriaJdbcTemplate(
            DataSource auditoriaDataSource) {

        return new JdbcTemplate(auditoriaDataSource);
    }
}
