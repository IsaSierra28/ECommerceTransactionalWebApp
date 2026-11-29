package com.example.ecommerce.service;

import com.example.ecommerce.dto.ProductRequest;
import com.example.ecommerce.dto.ProductResponse;
import com.example.ecommerce.exception.ForbiddenOperationException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.model.*;
import com.example.ecommerce.repository.CategoryRepository;
import com.example.ecommerce.repository.OrderItemRepository;
import com.example.ecommerce.repository.ProductRepository;
import com.example.ecommerce.repository.VendorRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Unit tests of ProductService (Case 1) with Mockito: the repositories are fake objects,
 * so we only test the business rules of the service.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock private ProductRepository productRepository;
    @Mock private CategoryRepository categoryRepository;
    @Mock private VendorRepository vendorRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private UserService userService;

    @InjectMocks private ProductService productService;

    private Vendor techStore;
    private Vendor bookWorld;
    private Category electronics;

    @BeforeEach
    void setUp() {
        techStore = vendor(1, "techstore", "TechStore Inc.");
        bookWorld = vendor(2, "bookworld", "BookWorld Ltd.");
        electronics = new Category();
        electronics.setId(1);
        electronics.setName("Electronics");
    }

    private Vendor vendor(int id, String username, String company) {
        AppUser user = new AppUser();
        user.setUsername(username);
        Vendor vendor = new Vendor();
        vendor.setId(id);
        vendor.setUser(user);
        vendor.setCompanyName(company);
        vendor.setActive(true);
        return vendor;
    }

    private ProductRequest request(int quantity) {
        return new ProductRequest(null, 1, "TS-NEW-001", "New product", "Description",
                new BigDecimal("10.00"), quantity);
    }

    @Test
    void vendorCreatesProductForTheirOwnCompany() {
        when(userService.getRole("techstore")).thenReturn("VENDOR");
        when(vendorRepository.findByUserUsername("techstore")).thenReturn(Optional.of(techStore));
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.createProduct(request(5), "techstore");

        assertEquals("TechStore Inc.", response.vendorName());
        assertEquals("IN_STOCK", response.status());
    }

    @Test
    void productWithQuantityZeroIsOutOfStock() {
        when(userService.getRole("techstore")).thenReturn("VENDOR");
        when(vendorRepository.findByUserUsername("techstore")).thenReturn(Optional.of(techStore));
        when(categoryRepository.findById(1)).thenReturn(Optional.of(electronics));
        when(productRepository.save(any(Product.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse response = productService.createProduct(request(0), "techstore");

        assertEquals("OUT_OF_STOCK", response.status());
    }

    @Test
    void customerCannotCreateProducts() {
        when(userService.getRole("maria")).thenReturn("CUSTOMER");

        assertThrows(ForbiddenOperationException.class, () -> productService.createProduct(request(5), "maria"));
        verify(productRepository, never()).save(any());
    }

    @Test
    void vendorCannotUpdateProductOfAnotherVendor() {
        Product book = new Product();
        book.setId(6);
        book.setSku("BW-JAV-001");
        book.setVendor(bookWorld);
        when(productRepository.findById(6)).thenReturn(Optional.of(book));
        when(userService.getRole("techstore")).thenReturn("VENDOR");

        assertThrows(ForbiddenOperationException.class,
                () -> productService.updateProduct(6, request(5), "techstore"));
        verify(productRepository, never()).save(any());
    }

    @Test
    void productNotFound() {
        when(productRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class, () -> productService.findById(999));
    }
}
