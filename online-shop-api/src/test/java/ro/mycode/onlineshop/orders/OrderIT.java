package ro.mycode.onlineshop.orders;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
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
import ro.mycode.onlineshop.orders.repository.OrderRepository;
import ro.mycode.onlineshop.products.model.Product;
import ro.mycode.onlineshop.products.repository.ProductRepository;
import ro.mycode.onlineshop.support.AuthSupport;
import ro.mycode.onlineshop.support.DatabaseCleaner;

@SpringBootTest
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class OrderIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private OrderRepository orderRepository;

    private AuthSupport auth;

    private Product keyboard;

    private String customer;

    private String admin;

    @BeforeEach
    void setUp() throws Exception {
        new DatabaseCleaner(jdbcTemplate).clean();
        auth = new AuthSupport();
        Category category = categoryRepository.save(Category.builder().name("Peripherals").build());
        keyboard = productRepository.save(Product.builder().name("Mechanical Keyboard")
                .price(new BigDecimal("349.90")).stock(5).category(category).build());
        customer = AuthSupport.bearer(auth.customerToken());
        admin = AuthSupport.bearer(auth.adminToken());
    }

    private void addToCart(String token, int quantity) throws Exception {
        mockMvc.perform(post("/api/cart/items").header("Authorization", token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": " + keyboard.getId() + ", \"quantity\": " + quantity + "}"))
                .andExpect(status().isOk());
    }

    private long placeOrder(String token) throws Exception {
        String response = mockMvc.perform(post("/api/orders").header("Authorization", token))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return ((Number) JsonPath.read(response, "$.id")).longValue();
    }

    private void setStatus(long orderId, String status) throws Exception {
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"" + status + "\"}"))
                .andExpect(status().isOk());
    }

    private int stock() {
        return productRepository.findById(keyboard.getId()).orElseThrow().getStock();
    }

    @Test
    void fullFlowRegisterOrderDecreasesStockAndCancelRestoresIt() throws Exception {
        // Arrange
        addToCart(customer, 2);

        // Act
        mockMvc.perform(post("/api/orders").header("Authorization", customer))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.total").value(699.80))
                .andExpect(jsonPath("$.items[0].productName").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$.items[0].unitPrice").value(349.90))
                .andExpect(jsonPath("$.items[0].lineTotal").value(699.80));

        // Assert
        assertThat(stock()).isEqualTo(3);
        mockMvc.perform(get("/api/cart").header("Authorization", customer))
                .andExpect(jsonPath("$.items.length()").value(0));
        long orderId = orderRepository.findAll().getFirst().getId();
        setStatus(orderId, "CANCELLED");
        assertThat(stock()).isEqualTo(5);
    }

    @Test
    void placeReturns409AndChangesNothingWhenStockIsInsufficient() throws Exception {
        // Arrange
        addToCart(customer, 6);

        // Act + Assert
        mockMvc.perform(post("/api/orders").header("Authorization", customer))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value(
                        "Insufficient stock for product 'Mechanical Keyboard': requested 6, available 5"));
        assertThat(stock()).isEqualTo(5);
        assertThat(orderRepository.count()).isZero();
        mockMvc.perform(get("/api/cart").header("Authorization", customer))
                .andExpect(jsonPath("$.items[0].quantity").value(6));
    }

    @Test
    void placeReturns409WhenCartIsEmpty() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/orders").header("Authorization", customer))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Cannot place an order with an empty cart"));
        assertThat(orderRepository.count()).isZero();
    }

    @Test
    void orderKeepsPriceAndNameAfterProductChanges() throws Exception {
        // Arrange
        addToCart(customer, 1);
        long orderId = placeOrder(customer);
        keyboard.setPrice(new BigDecimal("999.00"));
        keyboard.setName("Renamed Keyboard");
        productRepository.save(keyboard);

        // Act + Assert
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].unitPrice").value(349.90))
                .andExpect(jsonPath("$.items[0].productName").value("Mechanical Keyboard"));
    }

    @Test
    void orderOfAnotherUserReturns404() throws Exception {
        // Arrange
        addToCart(customer, 1);
        long orderId = placeOrder(customer);
        String other = AuthSupport.bearer(auth.otherCustomerToken());

        // Act + Assert
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", other))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/orders").header("Authorization", other))
                .andExpect(jsonPath("$.length()").value(0));
    }

    @Test
    void listReturnsNewestOrdersFirst() throws Exception {
        // Arrange
        addToCart(customer, 1);
        long first = placeOrder(customer);
        addToCart(customer, 1);
        long second = placeOrder(customer);

        // Act + Assert
        mockMvc.perform(get("/api/orders").header("Authorization", customer))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(second))
                .andExpect(jsonPath("$[1].id").value(first));
    }

    @Test
    void customerCannotUseAdminRoutes() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/admin/orders").header("Authorization", customer))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/admin/orders/1").header("Authorization", customer))
                .andExpect(status().isForbidden());
        mockMvc.perform(patch("/api/admin/orders/1/status").header("Authorization", customer)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"PAID\"}"))
                .andExpect(status().isForbidden());
    }

    @Test
    void ordersRequireToken() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/orders"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/orders"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/admin/orders/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void adminReadsAnyCustomersOrderWhileCustomerRouteStaysOwnOnly() throws Exception {
        // Arrange
        addToCart(customer, 1);
        long orderId = placeOrder(customer);

        // Act + Assert
        mockMvc.perform(get("/api/admin/orders/" + orderId).header("Authorization", admin))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId))
                .andExpect(jsonPath("$.customerEmail").isNotEmpty());
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", admin))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/admin/orders/999999").header("Authorization", admin))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminListsOrdersPaginatedAndFilteredByStatus() throws Exception {
        // Arrange
        addToCart(customer, 1);
        long paid = placeOrder(customer);
        addToCart(customer, 1);
        placeOrder(customer);
        setStatus(paid, "PAID");

        // Act + Assert
        mockMvc.perform(get("/api/admin/orders").header("Authorization", admin).param("size", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.totalElements").value(2))
                .andExpect(jsonPath("$.totalPages").value(2));
        mockMvc.perform(get("/api/admin/orders").header("Authorization", admin).param("status", "PAID"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(paid))
                .andExpect(jsonPath("$.content[0].customerEmail").isNotEmpty());
    }

    @Test
    void statusLifecycleFollowsAllowedTransitionsOnly() throws Exception {
        // Arrange
        addToCart(customer, 1);
        long orderId = placeOrder(customer);

        // Act + Assert
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"SHIPPED\"}"))
                .andExpect(status().isConflict());
        setStatus(orderId, "PAID");
        setStatus(orderId, "SHIPPED");
        mockMvc.perform(patch("/api/admin/orders/" + orderId + "/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"CANCELLED\"}"))
                .andExpect(status().isConflict());
        assertThat(stock()).isEqualTo(4);
    }

    @Test
    void updateStatusReturns404ForUnknownOrder() throws Exception {
        // Act + Assert
        mockMvc.perform(patch("/api/admin/orders/999999/status").header("Authorization", admin)
                        .contentType(MediaType.APPLICATION_JSON).content("{\"status\": \"PAID\"}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void cancelledOrderSurvivesDeletionOfItsProduct() throws Exception {
        // Arrange
        addToCart(customer, 2);
        long orderId = placeOrder(customer);
        mockMvc.perform(org.springframework.test.web.servlet.request.MockMvcRequestBuilders
                        .delete("/api/products/" + keyboard.getId()).header("Authorization", admin))
                .andExpect(status().isNoContent());

        // Act
        setStatus(orderId, "CANCELLED");

        // Assert
        mockMvc.perform(get("/api/orders/" + orderId).header("Authorization", customer))
                .andExpect(jsonPath("$.status").value("CANCELLED"))
                .andExpect(jsonPath("$.items[0].productId").doesNotExist())
                .andExpect(jsonPath("$.items[0].productName").value("Mechanical Keyboard"));
    }
}
