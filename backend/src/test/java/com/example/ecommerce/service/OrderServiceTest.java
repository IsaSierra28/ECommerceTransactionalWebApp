package com.example.ecommerce.service;

import com.example.ecommerce.dto.OrderItemRequest;
import com.example.ecommerce.dto.OrderRequest;
import com.example.ecommerce.dto.OrderResponse;
import com.example.ecommerce.dto.PaymentRequest;
import com.example.ecommerce.exception.InsufficientInventoryException;
import com.example.ecommerce.exception.ResourceNotFoundException;
import com.example.ecommerce.model.*;
import com.example.ecommerce.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.*;

/**
 * Unit tests of the purchase logic in OrderService, with Mockito.
 * The real rollback in SQL Server is tested in PurchaseTransactionIntegrationTest.
 */
@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class OrderServiceTest {

    @Mock private CustomerOrderRepository orderRepository;
    @Mock private OrderItemRepository orderItemRepository;
    @Mock private ProductRepository productRepository;
    @Mock private CustomerRepository customerRepository;
    @Mock private AddressRepository addressRepository;
    @Mock private VendorRepository vendorRepository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private PaymentRepository paymentRepository;
    @Mock private UserService userService;
    @Mock private PaymentService creditCardPaymentService;
    @Mock private PaymentService bankTransferPaymentService;

    private OrderService orderService;
    private Product keyboard;

    @BeforeEach
    void setUp() {
        orderService = new OrderService(orderRepository, orderItemRepository, productRepository,
                customerRepository, addressRepository, vendorRepository, invoiceRepository, paymentRepository,
                userService, creditCardPaymentService, bankTransferPaymentService);

        Customer maria = new Customer();
        maria.setId(1);
        maria.setFirstName("Maria");
        maria.setLastName("Lopez");
        Address address = new Address();
        address.setId(1);
        address.setCustomer(maria);
        address.setStreet("123 Saint-Denis Street");

        Vendor vendor = new Vendor();
        vendor.setActive(true);
        keyboard = new Product();
        keyboard.setId(1);
        keyboard.setName("Wireless Keyboard");
        keyboard.setPrice(new BigDecimal("49.99"));
        keyboard.setQuantity(3);
        keyboard.setVendor(vendor);

        when(customerRepository.findByUserUsername("maria")).thenReturn(Optional.of(maria));
        when(addressRepository.findById(1)).thenReturn(Optional.of(address));
        when(productRepository.findById(1)).thenReturn(Optional.of(keyboard));
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(invocation -> {
            CustomerOrder order = invocation.getArgument(0);
            order.setId(100);
            return order;
        });
        when(orderItemRepository.findByOrderId(anyInt())).thenReturn(List.of());
        when(paymentRepository.findByOrderId(anyInt())).thenReturn(List.of());
        when(invoiceRepository.findByOrderId(anyInt())).thenReturn(Optional.empty());
    }

    private OrderRequest order(int productId, int quantity, String method) {
        PaymentRequest payment = new PaymentRequest(method, new BigDecimal("1000.00"), null, null, null, null,
                null, null, null, null);
        return new OrderRequest(1, List.of(new OrderItemRequest(productId, quantity)), payment);
    }

    @Test
    void validPurchaseUpdatesInventoryAndCreatesInvoiceAndPayment() {
        Payment payment = new Payment();
        when(creditCardPaymentService.processPayment(any(), any(), any())).thenReturn(payment);

        OrderResponse response = orderService.placeOrder(order(1, 2, "CREDIT_CARD"), "maria");

        assertEquals(new BigDecimal("99.98"), response.total());   // 2 x 49.99 with BigDecimal
        assertEquals(1, keyboard.getQuantity());                     // 3 - 2
        verify(invoiceRepository).save(any(Invoice.class));
        verify(paymentRepository).save(payment);
    }

    @Test
    void insufficientInventoryThrowsExceptionAndNoPaymentIsRecorded() {
        assertThrows(InsufficientInventoryException.class,
                () -> orderService.placeOrder(order(1, 5, "CREDIT_CARD"), "maria"));

        // The exception stops the purchase. @Transactional makes the rollback of the order saved before.
        verify(invoiceRepository, never()).save(any());
        verify(paymentRepository, never()).save(any());
    }

    @Test
    void productNotFoundThrowsException() {
        when(productRepository.findById(999)).thenReturn(Optional.empty());

        assertThrows(ResourceNotFoundException.class,
                () -> orderService.placeOrder(order(999, 1, "CREDIT_CARD"), "maria"));
    }

    @Test
    void creditCardMethodUsesTheCreditCardImplementation() {
        when(creditCardPaymentService.processPayment(any(), any(), any())).thenReturn(new Payment());

        orderService.placeOrder(order(1, 1, "CREDIT_CARD"), "maria");

        verify(creditCardPaymentService).processPayment(any(), any(), any());
        verifyNoInteractions(bankTransferPaymentService);
    }

    @Test
    void bankTransferMethodUsesTheBankTransferImplementation() {
        when(bankTransferPaymentService.processPayment(any(), any(), any())).thenReturn(new Payment());

        orderService.placeOrder(order(1, 1, "BANK_TRANSFER"), "maria");

        verify(bankTransferPaymentService).processPayment(any(), any(), any());
        verifyNoInteractions(creditCardPaymentService);
    }
}
