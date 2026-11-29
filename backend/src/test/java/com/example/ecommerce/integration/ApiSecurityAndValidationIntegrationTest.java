package com.example.ecommerce.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Integration tests of the REST API with MockMvc: real controllers, real Spring Security,
 * real validation and real GlobalExceptionHandler. Only GET requests or requests that are rejected
 * are used, so the database is not changed.
 */
@SpringBootTest
@AutoConfigureMockMvc
class ApiSecurityAndValidationIntegrationTest {

    private static final String PASSWORD = "Password123!";   // test password of the sample data

    @Autowired private MockMvc mockMvc;

    private static final String INVALID_PRODUCT = """
            {"categoryId": 1, "sku": "", "name": "", "price": -5, "quantity": -1}
            """;

    @Test
    void anybodyCanSeeTheProducts() throws Exception {
        mockMvc.perform(get("/api/products"))
                .andExpect(status().isOk());
    }

    @Test
    void productNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/api/products/999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.message").value("Product 999 not found"));
    }

    @Test
    void createProductWithoutLoginReturns401() throws Exception {
        mockMvc.perform(post("/api/products").contentType(MediaType.APPLICATION_JSON).content(INVALID_PRODUCT))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void wrongPasswordReturns401() throws Exception {
        mockMvc.perform(get("/api/auth/me").with(httpBasic("maria", "wrong-password")))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void customerCannotCreateProductsReturns403() throws Exception {
        mockMvc.perform(post("/api/products").with(httpBasic("maria", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(INVALID_PRODUCT))
                .andExpect(status().isForbidden());
    }

    @Test
    void customerCannotManageVendorsReturns403() throws Exception {
        mockMvc.perform(get("/api/vendors").with(httpBasic("maria", PASSWORD)))
                .andExpect(status().isForbidden());
    }

    @Test
    void invalidProductReturns400WithFieldErrors() throws Exception {
        mockMvc.perform(post("/api/products").with(httpBasic("techstore", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(INVALID_PRODUCT))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.sku").value("SKU is required"))
                .andExpect(jsonPath("$.fieldErrors.name").value("Product name is required"))
                .andExpect(jsonPath("$.fieldErrors.price").value("Price must be greater than 0"))
                .andExpect(jsonPath("$.fieldErrors.quantity").value("Quantity must be 0 or more"));
    }

    @Test
    void vendorCannotEditProductOfAnotherVendorReturns403() throws Exception {
        String book = """
                {"categoryId": 2, "sku": "BW-JAV-001", "name": "Hacked", "price": 1.00, "quantity": 10}
                """;
        mockMvc.perform(put("/api/products/6").with(httpBasic("techstore", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(book))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.message").value("You can only manage your own products"));
    }

    @Test
    void invalidOrderReturns400() throws Exception {
        String emptyOrder = """
                {"addressId": 1, "items": [], "payment": {"method": "CASH", "amount": 0}}
                """;
        mockMvc.perform(post("/api/orders").with(httpBasic("maria", PASSWORD))
                        .contentType(MediaType.APPLICATION_JSON).content(emptyOrder))
                .andExpect(status().isBadRequest());
    }
}
