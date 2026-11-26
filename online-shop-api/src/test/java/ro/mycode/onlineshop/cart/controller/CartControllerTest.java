package ro.mycode.onlineshop.cart.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.security.Principal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.TestingAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.cart.dto.AddCartItemRequest;
import ro.mycode.onlineshop.cart.dto.CartItemResponse;
import ro.mycode.onlineshop.cart.dto.CartResponse;
import ro.mycode.onlineshop.cart.dto.UpdateCartItemRequest;
import ro.mycode.onlineshop.cart.exceptions.CartItemNotFoundException;
import ro.mycode.onlineshop.cart.service.CartCommandService;
import ro.mycode.onlineshop.cart.service.CartQueryService;
import ro.mycode.onlineshop.products.exceptions.ProductNotFoundException;

@WebMvcTest(CartController.class)
@AutoConfigureMockMvc(addFilters = false)
class CartControllerTest {

    private static final Principal ANA = new TestingAuthenticationToken("ana@example.com", null);

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CartQueryService cartQueryService;

    @MockitoBean
    private CartCommandService cartCommandService;

    private CartResponse cartResponse() {
        return new CartResponse(
                List.of(new CartItemResponse(1L, "Mechanical Keyboard", new BigDecimal("349.90"), 2, new BigDecimal("699.80"))),
                new BigDecimal("699.80"));
    }

    @Test
    void getCartReturns200WithItemsAndTotal() throws Exception {
        // Arrange
        when(cartQueryService.getCart("ana@example.com")).thenReturn(cartResponse());

        // Act + Assert
        mockMvc.perform(get("/api/cart").principal(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items[0].name").value("Mechanical Keyboard"))
                .andExpect(jsonPath("$.items[0].lineTotal").value(699.80))
                .andExpect(jsonPath("$.total").value(699.80));
    }

    @Test
    void addItemReturns200WithCart() throws Exception {
        // Arrange
        when(cartCommandService.addItem(eq("ana@example.com"), any(AddCartItemRequest.class))).thenReturn(cartResponse());

        // Act + Assert
        mockMvc.perform(post("/api/cart/items").principal(ANA).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": 1, \"quantity\": 2}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.items.length()").value(1));
    }

    @Test
    void addItemReturns404WhenProductIsMissing() throws Exception {
        // Arrange
        when(cartCommandService.addItem(eq("ana@example.com"), any(AddCartItemRequest.class)))
                .thenThrow(new ProductNotFoundException(99L));

        // Act + Assert
        mockMvc.perform(post("/api/cart/items").principal(ANA).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": 99, \"quantity\": 1}"))
                .andExpect(status().isNotFound());
    }

    @Test
    void addItemReturns400WhenQuantityIsZero() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/cart/items").principal(ANA).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"productId\": 1, \"quantity\": 0}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.quantity").exists());
    }

    @Test
    void updateItemReturns200WithCart() throws Exception {
        // Arrange
        when(cartCommandService.updateItem(eq("ana@example.com"), eq(1L), any(UpdateCartItemRequest.class)))
                .thenReturn(cartResponse());

        // Act + Assert
        mockMvc.perform(put("/api/cart/items/1").principal(ANA).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"quantity\": 2}"))
                .andExpect(status().isOk());
    }

    @Test
    void removeItemReturns204() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/cart/items/1").principal(ANA))
                .andExpect(status().isNoContent());
        verify(cartCommandService).removeItem("ana@example.com", 1L);
    }

    @Test
    void removeItemReturns404WhenProductIsNotInCart() throws Exception {
        // Arrange
        doThrow(new CartItemNotFoundException(5L)).when(cartCommandService).removeItem("ana@example.com", 5L);

        // Act + Assert
        mockMvc.perform(delete("/api/cart/items/5").principal(ANA))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product with id 5 is not in the cart"));
    }
}
