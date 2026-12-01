package ro.mycode.onlineshop.orders.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.support.JwtFixtures;
import ro.mycode.onlineshop.users.model.CurrentUser;
import ro.mycode.onlineshop.orders.dto.OrderItemResponse;
import ro.mycode.onlineshop.orders.dto.OrderResponse;
import ro.mycode.onlineshop.orders.dto.OrderSearchRequest;
import ro.mycode.onlineshop.orders.exceptions.EmptyCartException;
import ro.mycode.onlineshop.orders.exceptions.InsufficientStockException;
import ro.mycode.onlineshop.orders.exceptions.InvalidOrderStatusTransitionException;
import ro.mycode.onlineshop.orders.exceptions.OrderNotFoundException;
import ro.mycode.onlineshop.orders.model.OrderStatus;
import ro.mycode.onlineshop.orders.service.OrderCommandService;
import ro.mycode.onlineshop.orders.service.OrderQueryService;
import ro.mycode.onlineshop.system.PageResponse;

@WebMvcTest({OrderController.class, AdminOrderController.class})
@AutoConfigureMockMvc(addFilters = false)
class OrderControllerTest {

    private static final JwtAuthenticationToken ANA = JwtFixtures.customer();

    private static final CurrentUser ANA_USER = CurrentUser.from(ANA.getToken());

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private OrderQueryService orderQueryService;

    @MockitoBean
    private OrderCommandService orderCommandService;

    private OrderResponse orderResponse(OrderStatus status) {
        return new OrderResponse(3L, status, new BigDecimal("699.80"), Instant.parse("2026-01-15T10:00:00Z"),
                "ana@example.com",
                List.of(new OrderItemResponse(1L, "Mechanical Keyboard", new BigDecimal("349.90"), 2, new BigDecimal("699.80"))));
    }

    @Test
    void placeReturns201WithLocation() throws Exception {
        // Arrange
        when(orderCommandService.place(ANA_USER)).thenReturn(orderResponse(OrderStatus.NEW));

        // Act + Assert
        mockMvc.perform(post("/api/orders").principal(ANA))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/orders/3"))
                .andExpect(jsonPath("$.status").value("NEW"))
                .andExpect(jsonPath("$.items[0].lineTotal").value(699.80));
    }

    @Test
    void placeReturns409WhenCartIsEmpty() throws Exception {
        // Arrange
        when(orderCommandService.place(ANA_USER)).thenThrow(new EmptyCartException());

        // Act + Assert
        mockMvc.perform(post("/api/orders").principal(ANA))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Cannot place an order with an empty cart"));
    }

    @Test
    void placeReturns409WhenStockIsInsufficient() throws Exception {
        // Arrange
        when(orderCommandService.place(ANA_USER))
                .thenThrow(new InsufficientStockException("Mechanical Keyboard", 1, 5));

        // Act + Assert
        mockMvc.perform(post("/api/orders").principal(ANA))
                .andExpect(status().isConflict());
    }

    @Test
    void findAllReturnsOrdersOfCurrentUser() throws Exception {
        // Arrange
        when(orderQueryService.findAllByUser(ANA_USER)).thenReturn(List.of(orderResponse(OrderStatus.NEW)));

        // Act + Assert
        mockMvc.perform(get("/api/orders").principal(ANA))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void findByIdReturns404WhenOrderIsNotTheirs() throws Exception {
        // Arrange
        when(orderQueryService.findByIdForUser(ANA_USER, 9L)).thenThrow(new OrderNotFoundException(9L));

        // Act + Assert
        mockMvc.perform(get("/api/orders/9").principal(ANA))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminSearchReturnsPageAndPassesStatus() throws Exception {
        // Arrange
        when(orderQueryService.search(new OrderSearchRequest(OrderStatus.PAID, 0, 12)))
                .thenReturn(new PageResponse<>(List.of(orderResponse(OrderStatus.PAID)), 0, 12, 1, 1));

        // Act + Assert
        mockMvc.perform(get("/api/admin/orders").param("status", "PAID"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].status").value("PAID"))
                .andExpect(jsonPath("$.totalElements").value(1));
    }

    @Test
    void adminFindByIdReturnsAnyOrder() throws Exception {
        // Arrange
        when(orderQueryService.findById(3L)).thenReturn(orderResponse(OrderStatus.PAID));

        // Act + Assert
        mockMvc.perform(get("/api/admin/orders/3"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(3))
                .andExpect(jsonPath("$.customerEmail").value("ana@example.com"));
    }

    @Test
    void adminFindByIdReturns404WhenOrderDoesNotExist() throws Exception {
        // Arrange
        when(orderQueryService.findById(9L)).thenThrow(new OrderNotFoundException(9L));

        // Act + Assert
        mockMvc.perform(get("/api/admin/orders/9"))
                .andExpect(status().isNotFound());
    }

    @Test
    void adminFindByIdReturns400WhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/admin/orders/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("Invalid value 'abc'"));
    }

    @Test
    void adminSearchReturns400WhenSizeExceedsMaximum() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/admin/orders").param("size", "51"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void adminSearchReturns400WithCleanMessageWhenStatusIsUnknown() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/admin/orders").param("status", "BOGUS"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.status").value("Invalid value 'BOGUS'"));
    }

    @Test
    void adminSearchReturns400WithCleanMessageWhenPageIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/admin/orders").param("page", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.page").value("Invalid value 'abc'"));
    }

    @Test
    void getOrderReturns400WithCleanMessageWhenIdIsNotANumber() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/orders/abc").principal(ANA))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.id").value("Invalid value 'abc'"));
    }

    @Test
    void updateStatusReturns200() throws Exception {
        // Arrange
        when(orderCommandService.updateStatus(3L, OrderStatus.PAID)).thenReturn(orderResponse(OrderStatus.PAID));

        // Act + Assert
        mockMvc.perform(patch("/api/admin/orders/3/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"PAID\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PAID"));
    }

    @Test
    void updateStatusReturns409OnForbiddenTransition() throws Exception {
        // Arrange
        when(orderCommandService.updateStatus(3L, OrderStatus.NEW))
                .thenThrow(new InvalidOrderStatusTransitionException(3L, OrderStatus.PAID, OrderStatus.NEW));

        // Act + Assert
        mockMvc.perform(patch("/api/admin/orders/3/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"NEW\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Order 3 cannot move from PAID to NEW"));
    }

    @Test
    void updateStatusReturns400WhenStatusIsUnknown() throws Exception {
        // Act + Assert
        mockMvc.perform(patch("/api/admin/orders/3/status").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\": \"LOST\"}"))
                .andExpect(status().isBadRequest());
    }
}
