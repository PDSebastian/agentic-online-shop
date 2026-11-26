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
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class ProductIT {

    private static final String KEYBOARD_JSON = """
            {"name": "Mechanical Keyboard", "description": "Hot-swappable switches", "price": 349.90, "stock": 12}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ProductRepository productRepository;

    @BeforeEach
    void cleanDatabase() {
        productRepository.deleteAll();
    }

    @Test
    void createPersistsProductAndReturns201() throws Exception {
        // Act
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(KEYBOARD_JSON))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.createdAt").isNotEmpty());

        // Assert
        Product saved = productRepository.findAll().getFirst();
        assertThat(saved.getName()).isEqualTo("Mechanical Keyboard");
        assertThat(saved.getPrice()).isEqualByComparingTo("349.90");
        assertThat(saved.getStock()).isEqualTo(12);
    }

    @Test
    void createReturns409WhenNameAlreadyExists() throws Exception {
        // Arrange
        saveProduct("Mechanical Keyboard", "349.90", 12);

        // Act + Assert
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(KEYBOARD_JSON))
                .andExpect(status().isConflict());
        assertThat(productRepository.count()).isEqualTo(1);
    }

    @Test
    void findAllReturnsProductsSortedByName() throws Exception {
        // Arrange
        saveProduct("Wireless Mouse", "129.00", 30);
        saveProduct("Mechanical Keyboard", "349.90", 12);

        // Act + Assert
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$[1].name").value("Wireless Mouse"));
    }

    @Test
    void updateChangesStoredProduct() throws Exception {
        // Arrange
        Product mouse = saveProduct("Wireless Mouse", "129.00", 30);
        String updateJson = """
                {"name": "Wireless Mouse", "description": "Bluetooth", "price": 99.50, "stock": 7}
                """;

        // Act
        mockMvc.perform(put("/api/products/" + mouse.getId())
                        .contentType(MediaType.APPLICATION_JSON).content(updateJson))
                .andExpect(status().isOk());

        // Assert
        Product updated = productRepository.findById(mouse.getId()).orElseThrow();
        assertThat(updated.getDescription()).isEqualTo("Bluetooth");
        assertThat(updated.getPrice()).isEqualByComparingTo("99.50");
        assertThat(updated.getStock()).isEqualTo(7);
    }

    @Test
    void deleteRemovesProductAndSecondDeleteReturns404() throws Exception {
        // Arrange
        Product mouse = saveProduct("Wireless Mouse", "129.00", 30);

        // Act + Assert
        mockMvc.perform(delete("/api/products/" + mouse.getId()))
                .andExpect(status().isNoContent());
        mockMvc.perform(delete("/api/products/" + mouse.getId()))
                .andExpect(status().isNotFound());
        assertThat(productRepository.count()).isZero();
    }

    private Product saveProduct(String name, String price, int stock) {
        return productRepository.save(Product.builder()
                .name(name)
                .price(new BigDecimal(price))
                .stock(stock)
                .build());
    }
}
