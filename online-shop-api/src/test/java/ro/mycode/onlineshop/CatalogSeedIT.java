package ro.mycode.onlineshop;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.support.DatabaseCleaner;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CatalogSeedIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private DataSource dataSource;

    @BeforeEach
    void reapplySeed() {
        new DatabaseCleaner(jdbcTemplate).clean();
        new ResourceDatabasePopulator(new ClassPathResource("db/migration/V5__seed_catalog.sql")).execute(dataSource);
    }

    @Test
    void seedCreatesCategoriesAndProductsWithValidCategoryLinks() {
        // Act
        Integer categories = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM categories", Integer.class);
        Integer products = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM products", Integer.class);
        Integer linked = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM products p JOIN categories c ON c.id = p.category_id", Integer.class);

        // Assert
        assertThat(categories).isEqualTo(5);
        assertThat(products).isEqualTo(20);
        assertThat(linked).isEqualTo(20);
    }

    @Test
    void seededCatalogIsPublicAndPaginated() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/products").param("size", "50"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(20))
                .andExpect(jsonPath("$.content.length()").value(20));
    }
}
