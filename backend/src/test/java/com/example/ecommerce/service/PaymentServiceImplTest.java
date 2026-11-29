package com.example.ecommerce.service;

import com.example.ecommerce.dto.PaymentRequest;
import com.example.ecommerce.exception.InsufficientPaymentException;
import com.example.ecommerce.exception.PaymentFailedException;
import com.example.ecommerce.model.CustomerOrder;
import com.example.ecommerce.model.Payment;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Unit tests of the two implementations of PaymentService (Case 2).
 * They show that each implementation has different business rules.
 */
class PaymentServiceImplTest {

    private final PaymentService creditCard = new CreditCardPaymentServiceImpl();
    private final PaymentService bankTransfer = new BankTransferPaymentServiceImpl();
    private final CustomerOrder order = new CustomerOrder();

    private PaymentRequest card(String amount, String number, String expiry, String cvv) {
        return new PaymentRequest("CREDIT_CARD", new BigDecimal(amount), "Maria Lopez", number, expiry, cvv,
                null, null, null, null);
    }

    private PaymentRequest bank(String amount, String institution, String transit, String account) {
        return new PaymentRequest("BANK_TRANSFER", new BigDecimal(amount), null, null, null, null,
                "Maria Lopez", institution, transit, account);
    }

    // ---------- Credit card ----------

    @Test
    void validCreditCardPaymentIsApproved() {
        Payment payment = creditCard.processPayment(order, new BigDecimal("49.99"),
                card("49.99", "4111 1111 1111 1111", "12/30", "123"));

        assertEquals("CREDIT_CARD", payment.getPaymentMethod());
        assertEquals(new BigDecimal("49.99"), payment.getAmount());
    }

    @Test
    void creditCardWithWrongNumberIsRejected() {
        // 16 digits, but it does not pass the Luhn check
        assertThrows(PaymentFailedException.class, () -> creditCard.processPayment(order, new BigDecimal("49.99"),
                card("49.99", "4111 1111 1111 1112", "12/30", "123")));
    }

    @Test
    void expiredCreditCardIsRejected() {
        assertThrows(PaymentFailedException.class, () -> creditCard.processPayment(order, new BigDecimal("49.99"),
                card("49.99", "4111 1111 1111 1111", "01/20", "123")));
    }

    @Test
    void creditCardPaymentLowerThanTotalIsRejected() {
        assertThrows(InsufficientPaymentException.class, () -> creditCard.processPayment(order,
                new BigDecimal("49.99"), card("10.00", "4111 1111 1111 1111", "12/30", "123")));
    }

    @Test
    void creditCardCannotPayMoreThanTheCardLimit() {
        assertThrows(PaymentFailedException.class, () -> creditCard.processPayment(order, new BigDecimal("6000.00"),
                card("6000.00", "4111 1111 1111 1111", "12/30", "123")));
    }

    // ---------- Bank transfer ----------

    @Test
    void validBankTransferIsApproved() {
        Payment payment = bankTransfer.processPayment(order, new BigDecimal("6000.00"),
                bank("6000.00", "001", "12345", "1234567"));

        // Different rule: a bank transfer has no maximum amount
        assertEquals("BANK_TRANSFER", payment.getPaymentMethod());
        assertEquals(new BigDecimal("6000.00"), payment.getAmount());
    }

    @Test
    void bankTransferWithWrongTransitNumberIsRejected() {
        assertThrows(PaymentFailedException.class, () -> bankTransfer.processPayment(order, new BigDecimal("45.00"),
                bank("45.00", "001", "123", "1234567")));
    }

    @Test
    void bankTransferLowerThanTotalIsRejected() {
        assertThrows(InsufficientPaymentException.class, () -> bankTransfer.processPayment(order,
                new BigDecimal("45.00"), bank("20.00", "001", "12345", "1234567")));
    }
}
