package ro.mycode.onlineshop.cart;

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
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.TestcontainersConfiguration;
import ro.mycode.onlineshop.categories.model.Category;
import ro.mycode.onlineshop.categories.repository.CategoryRepository;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;
import ro.mycode.onlineshop.support.AuthSupport;
import ro.mycode.onlineshop.support.DatabaseCleaner;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class CartIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    private Product keyboard;

    private String customer;

    @BeforeEach
    void setUp() throws Exception {
        new DatabaseCleaner(jdbcTemplate).clean();
        Category category = categoryRepository.save(Category.builder().name("Peripherals").build());
        keyboard = productRepository.save(Product.builder().name("Mechanical Keyboard")
                .price(new BigDecimal("349.90")).stock(5).category(category).build());
        customer = AuthSupport.bearer(new AuthSupport(mockMvc).registerCustomer());
    }

    private void addToCart(int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": " + keyboard.getId() + ", \"quantity\": " + quantity + "}"))
                .andExpect(status().isOk());
    }

    @Test
    void newUserHasEmptyCart() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/cart").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(0))
                .andExpect(jsonPath("$.total").value(0));
    }

    @Test
    void addingSameProductTwiceSumsQuantity() throws Exception {
        // Arrange
        addToCart(2);

        // Act + Assert
        mockMvc.perform(post("/api/cart/items").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": " + keyboard.getId() + ", \"quantity\": 1}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1))
                .andExpect(jsonPath("$.items[0].quantity").value(3))
                .andExpect(jsonPath("$.items[0].lineTotal").value(1049.70))
                .andExpect(jsonPath("$.total").value(1049.70));
    }

    @Test
    void addItemReturns404ForUnknownProduct() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/cart/items").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": 999999, \"quantity\": 1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addItemReturns400WhenQuantityIsZero() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/cart/items").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": " + keyboard.getId() + ", \"quantity\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists());
    }

    @Test
    void updateItemReplacesQuantity() throws Exception {
        // Arrange
        addToCart(2);

        // Act + Assert
        mockMvc.perform(put("/api/cart/items/" + keyboard.getId()).header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 4}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].quantity").value(4));
    }

    @Test
    void updateItemReturns404WhenProductIsNotInCart() throws Exception {
        // Act + Assert
        mockMvc.perform(put("/api/cart/items/" + keyboard.getId()).header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"quantity\": 4}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void removeItemEmptiesCartAndSecondRemoveReturns404() throws Exception {
        // Arrange
        addToCart(2);

        // Act + Assert
        mockMvc.perform(delete("/api/cart/items/" + keyboard.getId()).header("Authorization", customer))
                .andExpect(status().isNoContent());
        mockMvc.perform(get("/api/cart").header("Authorization", customer))
                .andExpect(jsonPath("$.items.length()").value(0));
        mockMvc.perform(delete("/api/cart/items/" + keyboard.getId()).header("Authorization", customer))
                .andExpect(status().isNotFound());
    }

    @Test
    void cartsAreIsolatedPerUser() throws Exception {
        // Arrange
        addToCart(2);
        String other = AuthSupport.bearer(new AuthSupport(mockMvc).registerCustomer());

        // Act + Assert
        mockMvc.perform(get("/api/cart").header("Authorization", other))
                .andExpect(jsonPath("$.items.length()").value(0));
    }

    @Test
    void deletingProductRemovesItFromCarts() throws Exception {
        // Arrange
        addToCart(2);
        String admin = AuthSupport.bearer(new AuthSupport(mockMvc).adminToken());

        // Act
        mockMvc.perform(delete("/api/products/" + keyboard.getId()).header("Authorization", admin))
                .andExpect(status().isNoContent());

        // Assert
        mockMvc.perform(get("/api/cart").header("Authorization", customer))
                .andExpect(jsonPath("$.items.length()").value(0));
        assertThat(productRepository.count()).isZero();
    }

    @Test
    void cartReturns401WithoutToken() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/cart"))
                .andExpect(status().isUnauthorized());
    }
}
