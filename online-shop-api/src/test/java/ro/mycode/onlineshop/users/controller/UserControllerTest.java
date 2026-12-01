package ro.mycode.onlineshop.users.controller;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.support.JwtFixtures;

@WebMvcTest(UserController.class)
@AutoConfigureMockMvc(addFilters = false)
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void meReturnsCustomerBuiltFromToken() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/users/me").principal(JwtFixtures.customer()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value("sub-ana"))
                .andExpect(jsonPath("$.email").value("ana@example.com"))
                .andExpect(jsonPath("$.fullName").value("Ana Pop"))
                .andExpect(jsonPath("$.roles").value(Matchers.contains("CUSTOMER")))
                .andExpect(jsonPath("$.authorities").value(
                        Matchers.containsInAnyOrder("CART_MANAGE", "ORDER_CREATE", "ORDER_READ_OWN")));
    }

    @Test
    void meReturnsAdminWithEveryPermission() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/users/me").principal(JwtFixtures.admin()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.roles").value(Matchers.containsInAnyOrder("CUSTOMER", "ADMIN")))
                .andExpect(jsonPath("$.authorities").value(Matchers.hasItems("PRODUCT_WRITE", "ORDER_MANAGE")));
    }
}
