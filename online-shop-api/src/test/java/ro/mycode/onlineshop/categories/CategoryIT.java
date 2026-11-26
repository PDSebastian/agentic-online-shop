package ro.mycode.onlineshop.categories;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.TestcontainersConfiguration;
import ro.mycode.onlineshop.categories.model.Category;
import ro.mycode.onlineshop.categories.repository.CategoryRepository;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CategoryIT {

    private static final String PERIPHERALS_JSON = """
            {"name": "Peripherals"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void createPersistsCategoryAndReturns201() throws Exception {
        // Act
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content(PERIPHERALS_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber());

        // Assert
        assertThat(categoryRepository.findAll()).extracting(Category::getName).containsExactly("Peripherals");
    }

    @Test
    void createReturns409WhenNameAlreadyExists() throws Exception {
        // Arrange
        categoryRepository.save(Category.builder().name("Peripherals").build());

        // Act + Assert
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content(PERIPHERALS_JSON))
                .andExpect(status().isConflict());
        assertThat(categoryRepository.count()).isEqualTo(1);
    }

    @Test
    void findAllReturnsCategoriesSortedByName() throws Exception {
        // Arrange
        categoryRepository.save(Category.builder().name("Peripherals").build());
        categoryRepository.save(Category.builder().name("Audio").build());

        // Act + Assert
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Audio"))
                .andExpect(jsonPath("$[1].name").value("Peripherals"));
    }

    @Test
    void updateRenamesCategory() throws Exception {
        // Arrange
        Category category = categoryRepository.save(Category.builder().name("Peripherals").build());

        // Act
        mockMvc.perform(put("/api/categories/" + category.getId())
                        .contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"Accessories\"}"))
                .andExpect(status().isOk());

        // Assert
        assertThat(categoryRepository.findById(category.getId()).orElseThrow().getName()).isEqualTo("Accessories");
    }

    @Test
    void deleteReturns409WhenCategoryHasProducts() throws Exception {
        // Arrange
        Category category = categoryRepository.save(Category.builder().name("Peripherals").build());
        productRepository.save(Product.builder()
                .name("Wireless Mouse").price(new BigDecimal("129.00")).stock(30).category(category).build());

        // Act + Assert
        mockMvc.perform(delete("/api/categories/" + category.getId()))
                .andExpect(status().isConflict());
        assertThat(categoryRepository.count()).isEqualTo(1);
    }

    @Test
    void deleteRemovesEmptyCategoryAndSecondDeleteReturns404() throws Exception {
        // Arrange
        Category category = categoryRepository.save(Category.builder().name("Peripherals").build());

        // Act + Assert
        mockMvc.perform(delete("/api/categories/" + category.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/categories/" + category.getId()))
                .andExpect(status().isNotFound());
    }
}
