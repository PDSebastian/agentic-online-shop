package ro.mycode.onlineshop.products.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.categories.exceptions.CategoryNotFoundException;
import ro.mycode.onlineshop.products.ProductFixtures;
import ro.mycode.onlineshop.products.dto.ProductRequest;
import ro.mycode.onlineshop.products.dto.ProductSearchRequest;
import ro.mycode.onlineshop.products.exceptions.ProductAlreadyExistsException;
import ro.mycode.onlineshop.products.exceptions.ProductNotFoundException;
import ro.mycode.onlineshop.products.service.ProductCommandService;
import ro.mycode.onlineshop.products.service.ProductQueryService;
import ro.mycode.onlineshop.system.PageResponse;

@WebMvcTest(ProductController.class)
@AutoConfigureMockMvc(addFilters = false)
class ProductControllerTest {

    private static final String KEYBOARD_JSON = """
            {"name": "Mechanical Keyboard", "description": "Hot-swappable switches", "price": 349.90, "stock": 12, "categoryId": 1}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductQueryService productQueryService;

    @MockitoBean
    private ProductCommandService productCommandService;

    @Test
    void searchReturns200WithPageOfProducts() throws Exception {
        // Arrange
        when(productQueryService.search(any(ProductSearchRequest.class)))
                .thenReturn(new PageResponse<>(List.of(ProductFixtures.keyboardResponse(1L)), 0, 12, 1, 1));

        // Act + Assert
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content.length()").value(1))
                .andExpect(jsonPath("$.content[0].category.name").value("Peripherals"))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.size").value(12));
    }

    @Test
    void searchAppliesDefaultsAndPassesFilters() throws Exception {
        // Arrange
        when(productQueryService.search(any(ProductSearchRequest.class)))
                .thenReturn(new PageResponse<>(List.of(), 0, 12, 0, 0));

        // Act
        mockMvc.perform(get("/api/products").param("categoryId", "3").param("search", "key"))
                .andExpect(status().isOk());

        // Assert
        ArgumentCaptor<ProductSearchRequest> captor = ArgumentCaptor.forClass(ProductSearchRequest.class);
        verify(productQueryService).search(captor.capture());
        assertThat(captor.getValue()).isEqualTo(
                new ProductSearchRequest(3L, "key", 0, 12, "name", "asc"));
    }

    @Test
    void searchReturns400WhenSizeExceedsMaximum() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/products").param("size", "51"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.size").exists());
    }

    @Test
    void searchReturns400WhenSortFieldIsNotAllowed() throws Exception {
        // Act + Assert
        mockMvc.perform(get("/api/products").param("sort", "stock"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.sort").exists());
    }

    @Test
    void findByIdReturns200WhenProductExists() throws Exception {
        // Arrange
        when(productQueryService.findById(1L)).thenReturn(ProductFixtures.keyboardResponse(1L));

        // Act + Assert
        mockMvc.perform(get("/api/products/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.price").value(349.90));
    }

    @Test
    void findByIdReturns404WhenProductIsMissing() throws Exception {
        // Arrange
        when(productQueryService.findById(99L)).thenThrow(new ProductNotFoundException(99L));

        // Act + Assert
        mockMvc.perform(get("/api/products/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Product with id 99 was not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        // Arrange
        when(productCommandService.create(any(ProductRequest.class)))
                .thenReturn(ProductFixtures.keyboardResponse(1L));

        // Act + Assert
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(KEYBOARD_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/products/1"))
                .andExpect(jsonPath("$.id").value(1));
    }

    @Test
    void createReturns404WhenCategoryIsMissing() throws Exception {
        // Arrange
        when(productCommandService.create(any(ProductRequest.class)))
                .thenThrow(new CategoryNotFoundException(1L));

        // Act + Assert
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(KEYBOARD_JSON))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Category with id 1 was not found"));
    }

    @Test
    void createReturns409WhenNameIsTaken() throws Exception {
        // Arrange
        when(productCommandService.create(any(ProductRequest.class)))
                .thenThrow(new ProductAlreadyExistsException("Mechanical Keyboard"));

        // Act + Assert
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(KEYBOARD_JSON))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Product with name 'Mechanical Keyboard' already exists"));
    }

    @Test
    void createReturns400WithFieldErrorsWhenRequestIsInvalid() throws Exception {
        // Arrange
        String invalidJson = """
                {"name": "", "price": 0, "stock": -1}
                """;

        // Act + Assert
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(invalidJson))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.name").exists())
                .andExpect(jsonPath("$.errors.price").exists())
                .andExpect(jsonPath("$.errors.stock").exists())
                .andExpect(jsonPath("$.errors.categoryId").exists());
    }

    @Test
    void updateReturns200WithUpdatedProduct() throws Exception {
        // Arrange
        when(productCommandService.update(eq(1L), any(ProductRequest.class)))
                .thenReturn(ProductFixtures.keyboardResponse(1L));

        // Act + Assert
        mockMvc.perform(put("/api/products/1").contentType(MediaType.APPLICATION_JSON).content(KEYBOARD_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Mechanical Keyboard"));
    }

    @Test
    void deleteReturns204WhenProductExists() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/products/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns404WhenProductIsMissing() throws Exception {
        // Arrange
        doThrow(new ProductNotFoundException(99L)).when(productCommandService).delete(99L);

        // Act + Assert
        mockMvc.perform(delete("/api/products/99"))
                .andExpect(status().isNotFound());
    }
}
