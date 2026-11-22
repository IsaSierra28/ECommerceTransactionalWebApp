# Testing Evidence - E-Commerce Application

## 1. Introduction

This document shows the evidence that we tested our e-commerce application.

- **Backend testing:** we tested the REST API with **Swagger UI** (`http://localhost:8080/swagger-ui.html`).
- **UI testing:** we tested the complete application in the browser (`http://localhost:5173`), with the React
  frontend connected to the Spring Boot backend and the SQL Server database.

Test accounts used (password `Password123!` for all of them):

| Username | Role |
|---|---|
| maria | CUSTOMER |
| techstore | VENDOR (TechStore Inc.) |
| admin | ADMIN |

Test payment data: credit card `4111 1111 1111 1111`, expiry `12/30`, CVV `123`.

The tests cover the cases asked in the project description: valid purchase, insufficient inventory,
insufficient payment, invalid input, product not found, unauthorized access, forbidden operation and
transaction rollback.

## 2. Backend Tests (Swagger)

| ID | Test | User | Request | Expected | Result |
|---|---|---|---|---|---|
| B01 | List products (public) | none | GET /api/products | 200 | 200 - Pass |
| B02 | Product not found | none | GET /api/products/999 | 404 | 404 - Pass |
| B03 | Create without login (unauthorized) | none | POST /api/customers | 401 | 401 - Pass |
| B04 | Customer creates a product (forbidden) | maria | POST /api/products | 403 | 403 - Pass |
| B05 | Valid purchase (COMMIT) | maria | POST /api/orders | 201 | 201 - Pass |
| B06 | Insufficient inventory (ROLLBACK) | maria | POST /api/orders | 409 | 409 - Pass |
| B07 | Stock did not change after the rollback | maria | GET /api/products/1 | 200, quantity 16 | 200, quantity 16 - Pass |
| B08 | Insufficient payment (ROLLBACK) | maria | POST /api/orders | 409 | 409 - Pass |
| B09 | Wrong password | techstore | POST /api/products | 401 | 401 - Pass |
| B10 | Invalid input (backend validation) | techstore | POST /api/products | 400 | 400 - Pass |
| B11 | Vendor edits a product of another vendor | techstore | PUT /api/products/6 | 403 | 403 - Pass |
| B12 | Vendor creates a valid product | techstore | POST /api/products | 201 | 201 - Pass |

## 3. UI Tests (complete application)

| ID | Test | User | Expected | Result |
|---|---|---|---|---|
| U01 | Login with empty fields | none | Frontend validation messages | Pass |
| U02 | Login with a wrong password | none | "Wrong username or password" | Pass |
| U03 | Login and product list | maria | Products page, menu for CUSTOMER | Pass |
| U04 | Add quantity 0 to the cart | maria | Frontend validation message | Pass |
| U05 | Place order with empty payment | maria | Cart total, stock warning, payment validation | Pass |
| U06 | Buy 5 monitors (only 3 in stock) | maria | ROLLBACK message: insufficient inventory | Pass |
| U07 | Pay 10.00 for an order of 49.99 | maria | ROLLBACK message: insufficient payment | Pass |
| U08 | Valid purchase | maria | COMMIT message and invoice | Pass |
| U09 | My orders and invoices | maria | Only the orders of maria | Pass |
| U10 | Customer opens the Vendors page | maria | 403 Forbidden | Pass |
| U11 | New product with empty fields | admin | Frontend validation messages | Pass |
| U12 | Deactivate a vendor | admin | Vendor status changes to Inactive | Pass |

## 4. Backend Evidence

### B01 - List products (public) - 200

Anybody can see the products, without login. The API returns the products from the database.

![B01](backend/B01-get-products-200.png)

### B02 - Product not found - 404

We asked for product 999, which does not exist. The GlobalExceptionHandler returns 404 with a clear message.

![B02](backend/B02-product-not-found-404.png)

### B03 - Unauthorized access - 401

Without login, Spring Security does not allow creating data. The API returns 401.

![B03](backend/B03-create-customer-without-login-401.png)

### B04 - Forbidden operation - 403

maria is logged in, but her role is CUSTOMER, so she cannot create products. The API returns 403.

![B04](backend/B04-customer-creates-product-403.png)

### B05 - Valid purchase (COMMIT) - 201

maria buys 1 Wireless Mouse and pays 19.99 by credit card. The order, the order item, the inventory update,
the invoice and the payment are saved in one transaction.

![B05 request](backend/B05a-place-order-request.png)

![B05 response](backend/B05b-place-order-commit-201.png)

### B06 - Insufficient inventory (ROLLBACK) - 409

maria tries to buy 1 Wireless Keyboard and 5 monitors, but there are only 3 monitors. The order and the
keyboard stock update were already done inside the transaction, but the exception makes a rollback.

![B06](backend/B06-rollback-insufficient-inventory-409.png)

### B07 - The rollback left no partial changes - 200

After B06, the stock of the Wireless Keyboard is still 16. This shows that the rollback also undid the change
of the keyboard. In the database there was no new order, invoice or payment.

![B07](backend/B07-stock-unchanged-after-rollback-200.png)

### B08 - Insufficient payment (ROLLBACK) - 409

maria pays 10.00 for an order of 49.99. The payment is the last step of the transaction, so the order,
the item, the stock update and the invoice were rolled back.

![B08](backend/B08-rollback-insufficient-payment-409.png)

### B09 - Wrong password - 401

The password was typed with a mistake. Spring Security rejects the request with 401.

![B09](backend/B09-wrong-password-401.png)

### B10 - Invalid input (backend validation) - 400

The product has an empty SKU, an empty name, a negative price and a negative quantity. Bean Validation
(@NotBlank, @Positive, @PositiveOrZero) rejects it and returns every field error.

![B10](backend/B10-invalid-input-400.png)

### B11 - Vendor edits a product of another vendor - 403

techstore tries to change a product of BookWorld. ProductService checks the owner of the product and
returns 403. The product was not changed.

![B11](backend/B11-vendor-edits-other-vendor-product-403.png)

### B12 - Vendor creates a valid product - 201

techstore creates a new product. The vendorId is not sent: the backend uses the vendor of the logged user.

![B12](backend/B12-vendor-creates-product-201.png)

## 5. UI Evidence

### U01 - Login validation

The login form is validated in the browser before calling the API.

![U01](ui/U01-login-validation.png)

### U02 - Wrong password

The API returns 401 and the page shows a clear message.

![U02](ui/U02-login-wrong-password.png)

### U03 - Login and product list

After the login, the menu shows the options of the CUSTOMER role and the products come from the API.

![U03](ui/U03-login-success-products.png)

### U04 - Quantity validation

A quantity of 0 is not accepted. The cart does not change.

![U04](ui/U04-quantity-validation.png)

### U05 - Cart and payment validation

The cart shows the order total and a warning when the quantity is more than the stock. The payment form is
validated before sending the order.

![U05](ui/U05-cart-payment-validation.png)

### U06 - Rollback: insufficient inventory

The frontend sends the order, the backend rejects it and the page shows the ROLLBACK message.

![U06](ui/U06-rollback-insufficient-inventory.png)

### U07 - Rollback: insufficient payment

![U07](ui/U07-rollback-insufficient-payment.png)

### U08 - Successful transaction (COMMIT) and invoice

The purchase is saved and the page shows the invoice. The order number is #10 because the orders that
were rolled back (6 to 9) used those numbers before the rollback.

![U08](ui/U08-purchase-commit-invoice.png)

### U09 - My orders and invoices

The customer sees only their own orders and invoices.

![U09](ui/U09-my-orders-invoices.png)

### U10 - Forbidden page for a customer

maria opens /vendors by typing the address. The page shows 403 Forbidden. The backend also returns 403.

![U10](ui/U10-customer-forbidden-page.png)

### U11 - Product form validation (admin)

![U11](ui/U11-admin-product-form-validation.png)

### U12 - Deactivate a vendor (admin)

The admin deactivated a vendor. After the test the vendor was activated again.

![U12](ui/U12-admin-deactivate-vendor.png)

## 6. Conclusion

All the backend and UI tests passed. The application validates the data in the frontend and in the
backend, protects the API with Spring Security (401 and 403), and the purchase is a real transaction:
it is saved completely (COMMIT) or not saved at all (ROLLBACK).
