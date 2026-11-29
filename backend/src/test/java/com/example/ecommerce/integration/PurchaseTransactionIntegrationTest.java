package com.example.ecommerce.integration;

import com.example.ecommerce.dto.OrderItemRequest;
import com.example.ecommerce.dto.OrderRequest;
import com.example.ecommerce.dto.OrderResponse;
import com.example.ecommerce.dto.PaymentRequest;
import com.example.ecommerce.exception.InsufficientInventoryException;
import com.example.ecommerce.exception.InsufficientPaymentException;
import com.example.ecommerce.repository.*;
import com.example.ecommerce.service.OrderService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Integration tests of the purchase transaction with the real SQL Server database.
 *
 * The rollback tests are NOT annotated with @Transactional: OrderService.placeOrder() runs its own
 * transaction, and we check after the exception that nothing was saved in the database.
 */
@SpringBootTest
class PurchaseTransactionIntegrationTest {

    private static final int KEYBOARD = 1;   // 49.99, enough stock
    private static final int MONITOR = 3;    // 159.99, only 3 in stock

    @Autowired private OrderService orderService;
    @Autowired private CustomerOrderRepository orderRepository;
    @Autowired private OrderItemRepository orderItemRepository;
    @Autowired private InvoiceRepository invoiceRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private ProductRepository productRepository;

    private OrderRequest order(List<OrderItemRequest> items, String amount) {
        PaymentRequest payment = new PaymentRequest("CREDIT_CARD", new BigDecimal(amount), "Maria Lopez",
                "4111 1111 1111 1111", "12/30", "123", null, null, null, null);
        return new OrderRequest(1, items, payment);
    }

    private long[] countRows() {
        return new long[]{orderRepository.count(), orderItemRepository.count(),
                invoiceRepository.count(), paymentRepository.count()};
    }

    @Test
    void insufficientInventoryRollsBackEverything() {
        long[] before = countRows();
        int keyboardStockBefore = productRepository.findById(KEYBOARD).orElseThrow().getQuantity();

        // 1 keyboard (enough stock) + 999 monitors (not enough stock)
        OrderRequest request = order(List.of(new OrderItemRequest(KEYBOARD, 1),
                new OrderItemRequest(MONITOR, 999)), "200000.00");

        assertThrows(InsufficientInventoryException.class, () -> orderService.placeOrder(request, "maria"));

        // No partial order: no order, no items, no invoice, no payment, and the keyboard stock did not change
        assertArrayEquals(before, countRows());
        assertEquals(keyboardStockBefore, productRepository.findById(KEYBOARD).orElseThrow().getQuantity());
    }

    @Test
    void insufficientPaymentRollsBackEverything() {
        long[] before = countRows();
        int keyboardStockBefore = productRepository.findById(KEYBOARD).orElseThrow().getQuantity();

        OrderRequest request = order(List.of(new OrderItemRequest(KEYBOARD, 1)), "10.00");

        assertThrows(InsufficientPaymentException.class, () -> orderService.placeOrder(request, "maria"));

        assertArrayEquals(before, countRows());
        assertEquals(keyboardStockBefore, productRepository.findById(KEYBOARD).orElseThrow().getQuantity());
    }

    /**
     * The test itself runs in a transaction that is rolled back at the end,
     * so this successful purchase does not stay in the database.
     */
    @Test
    @Transactional
    void validPurchaseSavesOrderItemsInvoicePaymentAndUpdatesStock() {
        long[] before = countRows();
        int keyboardStockBefore = productRepository.findById(KEYBOARD).orElseThrow().getQuantity();

        OrderResponse response = orderService.placeOrder(
                order(List.of(new OrderItemRequest(KEYBOARD, 2)), "99.98"), "maria");

        assertEquals(new BigDecimal("99.98"), response.total());
        assertEquals("PAID", response.status());
        assertNotNull(response.invoice());
        assertEquals(1, response.payments().size());

        long[] after = countRows();
        assertEquals(before[0] + 1, after[0]);   // 1 order
        assertEquals(before[1] + 1, after[1]);   // 1 order item
        assertEquals(before[2] + 1, after[2]);   // 1 invoice
        assertEquals(before[3] + 1, after[3]);   // 1 payment
        assertEquals(keyboardStockBefore - 2, productRepository.findById(KEYBOARD).orElseThrow().getQuantity());
    }
}
