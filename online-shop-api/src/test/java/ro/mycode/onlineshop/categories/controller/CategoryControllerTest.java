package ro.mycode.onlineshop.categories.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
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
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ro.mycode.onlineshop.categories.CategoryFixtures;
import ro.mycode.onlineshop.categories.dto.CategoryRequest;
import ro.mycode.onlineshop.categories.exceptions.CategoryAlreadyExistsException;
import ro.mycode.onlineshop.categories.exceptions.CategoryInUseException;
import ro.mycode.onlineshop.categories.exceptions.CategoryNotFoundException;
import ro.mycode.onlineshop.categories.service.CategoryCommandService;
import ro.mycode.onlineshop.categories.service.CategoryQueryService;

@WebMvcTest(CategoryController.class)
@AutoConfigureMockMvc(addFilters = false)
class CategoryControllerTest {

    private static final String PERIPHERALS_JSON = """
            {"name": "Peripherals"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryQueryService categoryQueryService;

    @MockitoBean
    private CategoryCommandService categoryCommandService;

    @Test
    void findAllReturns200WithCategories() throws Exception {
        // Arrange
        when(categoryQueryService.findAll()).thenReturn(List.of(CategoryFixtures.peripheralsResponse(1L)));

        // Act + Assert
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Peripherals"));
    }

    @Test
    void findByIdReturns404WhenCategoryIsMissing() throws Exception {
        // Arrange
        when(categoryQueryService.findById(99L)).thenThrow(new CategoryNotFoundException(99L));

        // Act + Assert
        mockMvc.perform(get("/api/categories/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Category with id 99 was not found"));
    }

    @Test
    void createReturns201WithLocation() throws Exception {
        // Arrange
        when(categoryCommandService.create(any(CategoryRequest.class)))
                .thenReturn(CategoryFixtures.peripheralsResponse(1L));

        // Act + Assert
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content(PERIPHERALS_JSON))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", "/api/categories/1"))
                .andExpect(jsonPath("$.name").value("Peripherals"));
    }

    @Test
    void createReturns409WhenNameIsTaken() throws Exception {
        // Arrange
        when(categoryCommandService.create(any(CategoryRequest.class)))
                .thenThrow(new CategoryAlreadyExistsException("Peripherals"));

        // Act + Assert
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content(PERIPHERALS_JSON))
                .andExpect(status().isConflict());
    }

    @Test
    void createReturns400WhenNameIsBlank() throws Exception {
        // Act + Assert
        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON).content("{\"name\": \"\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void updateReturns200WithUpdatedCategory() throws Exception {
        // Arrange
        when(categoryCommandService.update(eq(1L), any(CategoryRequest.class)))
                .thenReturn(CategoryFixtures.peripheralsResponse(1L));

        // Act + Assert
        mockMvc.perform(put("/api/categories/1").contentType(MediaType.APPLICATION_JSON).content(PERIPHERALS_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Peripherals"));
    }

    @Test
    void deleteReturns204WhenCategoryIsEmpty() throws Exception {
        // Act + Assert
        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isNoContent());
    }

    @Test
    void deleteReturns409WhenCategoryHasProducts() throws Exception {
        // Arrange
        doThrow(new CategoryInUseException(1L)).when(categoryCommandService).delete(1L);

        // Act + Assert
        mockMvc.perform(delete("/api/categories/1"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.detail").value("Category with id 1 still has products"));
    }
}
