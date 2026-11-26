package ro.mycode.onlineshop.products;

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
import ro.mycode.onlineshop.support.AuthSupport;
import ro.mycode.onlineshop.categories.model.Category;
import ro.mycode.onlineshop.categories.repository.CategoryRepository;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProductIT {

    @Autowired
    private MockMvc mockMvc;

    private AuthSupport auth;

    private String adminToken;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    private Category peripherals;

    private Category audio;

    @BeforeEach
    void cleanDatabase() throws Exception {
        auth = new AuthSupport(mockMvc);
        adminToken = AuthSupport.bearer(auth.adminToken());
        productRepository.deleteAll();
        categoryRepository.deleteAll();
        peripherals = categoryRepository.save(Category.builder().name("Peripherals").build());
        audio = categoryRepository.save(Category.builder().name("Audio").build());
    }

    @Test
    void createPersistsProductAndReturns201() throws Exception {
        // Act
        mockMvc.perform(post("/api/products").header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON).content(keyboardJson(peripherals.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isNotEmpty())
                .andExpect(jsonPath("$.category.name").value("Peripherals"));

        // Assert
        Product saved = productRepository.findAll().getFirst();
        assertThat(saved.getName()).isEqualTo("Mechanical Keyboard");
        assertThat(saved.getPrice()).isEqualByComparingTo("349.90");
        assertThat(saved.getStock()).isEqualTo(12);
    }

    @Test
    void createReturns404WhenCategoryDoesNotExist() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/products").header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON).content(keyboardJson(999999L)))
                .andExpect(status().isNotFound());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void createReturns409WhenNameAlreadyExists() throws Exception {
        // Arrange
        saveProduct("Mechanical Keyboard", "349.90", 12, peripherals);

        // Act + Assert
        mockMvc.perform(post("/api/products").header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON).content(keyboardJson(peripherals.getId())))
                .andExpect(status().isConflict());
        assertThat(productRepository.count()).isEqualTo(1);
    }

    @Test
    void searchReturnsFirstPageSortedByNameByDefault() throws Exception {
        // Arrange
        saveProduct("Wireless Mouse", "129.00", 30, peripherals);
        saveProduct("Mechanical Keyboard", "349.90", 12, peripherals);

        // Act + Assert
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$.content[1].name").value("Wireless Mouse"))
                .andExpect(jsonPath("$.page").value(0))
                .andExpect(jsonPath("$.size").value(12))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void searchFiltersByCategory() throws Exception {
        // Arrange
        saveProduct("Wireless Mouse", "129.00", 30, peripherals);
        saveProduct("Studio Headphones", "499.00", 8, audio);

        // Act + Assert
        mockMvc.perform(get("/api/products").param("categoryId", audio.getId().toString()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Studio Headphones"));
    }

    @Test
    void searchMatchesNameIgnoringCase() throws Exception {
        // Arrange
        saveProduct("Wireless Mouse", "129.00", 30, peripherals);
        saveProduct("Mechanical Keyboard", "349.90", 12, peripherals);

        // Act + Assert
        mockMvc.perform(get("/api/products").param("search", "KEYB"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Mechanical Keyboard"));
    }

    @Test
    void searchSortsByPriceDescendingAndPaginates() throws Exception {
        // Arrange
        saveProduct("Wireless Mouse", "129.00", 30, peripherals);
        saveProduct("Mechanical Keyboard", "349.90", 12, peripherals);
        saveProduct("Studio Headphones", "499.00", 8, audio);

        // Act + Assert
        mockMvc.perform(get("/api/products")
                        .param("sort", "price").param("direction", "desc").param("size", "2").param("page", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].name").value("Wireless Mouse"))
                .andExpect(jsonPath("$.totalElements").value(3))
                .andExpect(jsonPath("$.totalPages").value(2));
    }

    @Test
    void searchReturns400WhenSizeIsAboveMaximum() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/products").param("size", "100"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateChangesStoredProductAndCategory() throws Exception {
        // Arrange
        Product mouse = saveProduct("Wireless Mouse", "129.00", 30, peripherals);
        String updateJson = """
                {"name": "Wireless Mouse", "description": "Bluetooth", "price": 99.50, "stock": 7, "categoryId": %d}
                """.formatted(audio.getId());

        // Act
        mockMvc.perform(put("/api/products/" + mouse.getId())
                        .header("Authorization", adminToken).contentType(MediaType.APPLICATION_JSON).content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.category.name").value("Audio"));

        // Assert
        Product updated = productRepository.findById(mouse.getId()).orElseThrow();
        assertThat(updated.getDescription()).isEqualTo("Bluetooth");
        assertThat(updated.getPrice()).isEqualByComparingTo("99.50");
        assertThat(updated.getStock()).isEqualTo(7);
        assertThat(updated.getCategory().getId()).isEqualTo(audio.getId());
    }

    @Test
    void deleteRemovesProductAndSecondDeleteReturns404() throws Exception {
        // Arrange
        Product mouse = saveProduct("Wireless Mouse", "129.00", 30, peripherals);

        // Act + Assert
        mockMvc.perform(delete("/api/products/" + mouse.getId()).header("Authorization", adminToken))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/products/" + mouse.getId()).header("Authorization", adminToken))
                .andExpect(status().isNotFound());
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void writeReturns401WithoutToken() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(keyboardJson(peripherals.getId())))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void writeReturns403ForCustomer() throws Exception {
        // Arrange
        String customerToken = AuthSupport.bearer(auth.registerCustomer());

        // Act + Assert
        mockMvc.perform(post("/api/products").header("Authorization", customerToken)
                        .contentType(MediaType.APPLICATION_JSON).content(keyboardJson(peripherals.getId())))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.detail").isNotEmpty());
    }

    @Test
    void readIsPublic() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk());
    }

    private String keyboardJson(Long categoryId) {
        return """
                {"name": "Mechanical Keyboard", "description": "Hot-swappable switches", "price": 349.90, "stock": 12, "categoryId": %d}
                """.formatted(categoryId);
    }

    private Product saveProduct(String name, String price, int stock, Category category) {
        return productRepository.save(Product.builder()
                .name(name)
                .price(new BigDecimal(price))
                .stock(stock)
                .category(category)
                .build());
    }
}
