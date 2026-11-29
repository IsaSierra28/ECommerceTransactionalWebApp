# E-Commerce Transactional Web Application

## 1. Project Name

**E-Commerce Transactional Web Application** (E-Commerce Store)

Author: Isabela Sierra

## 2. Project Description

An online store where **vendors** sell products and **customers** buy them. An **admin** manages the vendors
and the customers.

The main goal of the project is a real **transactional purchase**: when a customer buys, the order, the order
items, the inventory update, the invoice and the payment are saved in **one database transaction**.
Either everything is saved (**COMMIT**) or nothing is saved (**ROLLBACK**). The application also prevents
two customers from buying the last unit of a product at the same time.

## 3. Main Features

- Login with three roles: **ADMIN**, **VENDOR** and **CUSTOMER**
- Product list (public) with a filter by category
- Product management: create, update and delete (ADMIN, or VENDOR for their own products)
- Vendor management: create, update, activate/deactivate and delete (ADMIN)
- Customer management: create, update and delete (ADMIN)
- Shopping cart, shipping address and payment by **credit card** or **bank transfer**
- Purchase transaction with **COMMIT** or **ROLLBACK**, and the result shown in the UI
- Invoice for each completed order, and an orders page for each role
- Frontend validation and backend validation with clear messages
- Inventory concurrency protection (optimistic locking)
- SQL Server trigger that sets the product status to OUT_OF_STOCK when the quantity is 0
- REST API documented with Swagger
- Automated backend and frontend tests

## 4. Technologies Used

| Layer | Technologies |
|---|---|
| Frontend | Vite, React 19, TypeScript, React Bootstrap, React Router, Vitest, React Testing Library |
| Backend | Java 25 (works with Java 21 or above), Spring Boot 4.1, Spring MVC (REST), Spring Data JPA (Hibernate), Spring Security, Jakarta Bean Validation, springdoc-openapi (Swagger), Maven, JUnit 5, Mockito |
| Database | Microsoft SQL Server 2022 |
| Tools | IntelliJ IDEA, VS Code, SQL Server Management Studio, Git, GitHub |

## 5. System Requirements

- Java JDK 25 (the project uses Java 25; Java 21 or above is required by the course)
- Node.js 20 or above (with npm)
- Microsoft SQL Server 2019/2022 and SQL Server Management Studio (SSMS)
- Maven is **not** needed: the backend includes the Maven wrapper (`mvnw`)

## 6. Database Setup

The scripts are in the folder `database/`. Connect to `localhost` in SSMS with Windows Authentication and run
them in this order:

| Order | Script | What it does |
|---|---|---|
| 1 | `create_database.sql` | Creates the database ECommerceDB |
| 2 | `create_tables.sql` | Creates the 11 tables with primary keys, foreign keys, UNIQUE, CHECK and DEFAULT constraints |
| 3 | `create_triggers.sql` | Creates the trigger `trg_product_update_status` (works with many rows) |
| 4 | `insert_sample_data.sql` | Inserts the test users, vendors, customers, products and one order |
| 5 | `test_trigger.sql` | Demonstrates the trigger inside a transaction that is rolled back |
| 6 | `create_app_login.sql` | Creates the login `ecommerce_app` used by the backend (replace the password first) |

SQL Server must also accept connections from the application:

1. SSMS: right click the server -> Properties -> Security -> **SQL Server and Windows Authentication mode**.
2. SQL Server Configuration Manager: Protocols for MSSQLSERVER -> **TCP/IP: Enabled**, IPAll TCP Port **1433**.
3. Restart SQL Server.

The database design documents (conceptual and logical schema) are in the folder `docs/`.

## 7. Backend Setup

1. Create the Windows environment variable **`DB_PASSWORD`** with the password of the login `ecommerce_app`
   (Windows key -> "Edit environment variables for your account" -> New).
   Optional: `DB_USERNAME` (default `ecommerce_app`).
2. Open the folder `backend/` in IntelliJ IDEA (or use the terminal).
3. `application.properties` reads the password with `${DB_PASSWORD}`, so no password is written in the code.

## 8. Frontend Setup

```bash
cd frontend
npm install
```

The frontend calls the API at `http://localhost:8080/api` (file `src/services/api.ts`).

## 9. How to Run the Application

1. Start the backend (port 8080):
   - IntelliJ: run `EcommerceApplication`, or
   - Terminal: `cd backend` then `mvnw spring-boot:run`
2. Start the frontend (port 5173):

   ```bash
   cd frontend
   npm run dev
   ```

3. Open **http://localhost:5173** and log in with a test account.

## 10. Test Accounts and Roles

All test users have the password **`Password123!`** (saved in the database as a BCrypt hash).

| Username | Role | What the user can do |
|---|---|---|
| admin | ADMIN | Manage products, vendors and customers; see all orders and invoices |
| techstore | VENDOR (TechStore Inc.) | Manage own products; see orders with own products |
| bookworld | VENDOR (BookWorld Ltd.) | Manage own products; see orders with own products |
| maria | CUSTOMER | Buy products; see own orders and invoices |
| john | CUSTOMER | Buy products; see own orders and invoices |

Test payment data: credit card `4111 1111 1111 1111`, expiry `12/30`, CVV `123`.
Bank transfer: institution `001`, transit `12345`, account `1234567`.

## 11. Swagger URL

- Swagger UI: **http://localhost:8080/swagger-ui.html**
- OpenAPI JSON: http://localhost:8080/v3/api-docs

Click **Authorize** and log in with a test account. Each endpoint shows its parameters, request body,
responses and error responses (400, 401, 403, 404, 409).

## 12. API Information

| Method | Endpoint | Who |
|---|---|---|
| GET | /api/products, /api/products/{id}, /api/categories | Everybody |
| POST, PUT, DELETE | /api/products, /api/products/{id} | ADMIN, VENDOR (own products) |
| GET, POST, PUT, DELETE | /api/vendors, /api/vendors/{id} | ADMIN |
| PATCH | /api/vendors/{id}/activate, /api/vendors/{id}/deactivate | ADMIN |
| GET, POST, PUT, DELETE | /api/customers, /api/customers/{id} | ADMIN |
| GET | /api/customers/me, /api/customers/me/addresses | CUSTOMER |
| POST | /api/orders (purchase transaction) | CUSTOMER |
| GET | /api/orders, /api/orders/{id} | ADMIN (all), VENDOR (own products), CUSTOMER (own) |
| GET | /api/invoices, /api/invoices/{id} | ADMIN (all), CUSTOMER (own) |
| GET | /api/auth/me | Any logged user |

All the endpoints use JSON and DTOs (records with Bean Validation). Errors always return the same JSON:

```json
{ "timestamp": "...", "status": 409, "error": "Conflict",
  "message": "Insufficient inventory for '24 inch Monitor': requested 5, available 3",
  "path": "/api/orders", "fieldErrors": null }
```

| Code | When |
|---|---|
| 200 / 201 / 204 | OK / created / deleted |
| 400 | Invalid input (Bean Validation) or invalid payment data |
| 401 | Not logged in or wrong password |
| 403 | The role or the owner is not allowed |
| 404 | Resource not found |
| 409 | Insufficient inventory, insufficient payment, duplicated data, concurrent purchase |
| 500 | Unexpected error (no internal details are shown) |

### Architecture

```text
React + TypeScript  --HTTP/JSON-->  Controller -> Service -> Repository -> JPA/Hibernate -> SQL Server
```

- `controller/` only handles HTTP (requests, DTOs, status codes).
- `service/` has all the business rules and the transactions.
- `repository/` uses Spring Data JPA. `model/` has the 11 JPA entities. `dto/` has the request/response records.
- `exception/` has the centralized error handling (`@RestControllerAdvice`). `security/` and `config/` have the configuration.

**Case 1 - Service only:** `ProductService` is a concrete `@Service` class. There is only one way to manage
products, so an interface + implementation would add files without any benefit.

**Case 2 - Interface + two implementations:** `PaymentService` has two implementations with different rules:

| | CreditCardPaymentServiceImpl | BankTransferPaymentServiceImpl |
|---|---|---|
| Bean name | `creditCardPaymentService` | `bankTransferPaymentService` |
| Validates | Card holder, card number (16 digits + Luhn check), expiry date, CVV | Account holder, institution (3 digits), transit (5 digits), account (7-12 digits) |
| Maximum | 5,000.00 per payment | No maximum |

`OrderService` receives both with `@Qualifier("creditCardPaymentService")` and `@Qualifier("bankTransferPaymentService")`
and chooses one with the payment method of the order. Multiple implementations are appropriate because each
payment method has its own rules, and a new method (for example PayPal) can be added without changing
`OrderService`.

## 13. Security Information

- **Authentication:** HTTP Basic. Spring Security checks the username and the BCrypt password hash in the
  `app_user` table (`CustomUserDetailsService`). The API is stateless (no session).
- **Passwords:** never saved as plain text. They are saved with `BCryptPasswordEncoder`.
- **Authorization:** each endpoint is allowed only for some roles (`SecurityConfig`). The services also check
  the owner of the data (a vendor can only change their own products, a customer only sees their own orders).
  Hiding buttons in React is only for a better experience: the backend always enforces the authorization.
- **CORS:** only `http://localhost:5173` can call the API from the browser.
- **No secrets in Git:** the database password is read from the environment variable `DB_PASSWORD`.
  The application login only has `db_datareader` and `db_datawriter` (least privilege).
- Card numbers and bank account numbers are only validated, never saved.

## 14. Transaction and Rollback Explanation

`OrderService.placeOrder()` is annotated with `@Transactional`. In **one transaction** it:

1. Verifies the customer and the shipping address
2. Verifies the products (they exist, the vendor is active)
3. Calculates the order total with `BigDecimal`
4. Creates the order
5. Checks the inventory, creates the order items and updates the inventory
6. Creates the invoice
7. Processes the payment with the selected `PaymentService` implementation and records it
8. **COMMIT**

If any step throws an exception (insufficient inventory, insufficient payment, invalid card...), Spring makes a
**ROLLBACK**: no order, no order items, no inventory change, no invoice and no payment remain in the database.

Evidence: `PurchaseTransactionIntegrationTest` checks it with the real database, and the screenshots
`07-rollback-inventory.png` and `08-rollback-payment.png` show it in the UI. The order numbers also show it:
an order that was rolled back used an ID, so the next committed order "jumps" numbers.

## 15. Concurrency Approach

The `Product` entity has a `@Version` column (**optimistic locking**). When the inventory is updated, Hibernate
runs `UPDATE ... WHERE product_id = ? AND version = ?`.

If two customers buy the last unit at the same time, only the first update is accepted. The second transaction
fails (Hibernate detects that the version changed, or SQL Server detects the conflict with its locks), it is
rolled back and the API returns **409 Conflict**. The inventory can never be oversold. We chose optimistic
locking because conflicts are rare in a store, and it does not block the products for other customers.

## 16. Testing Instructions

**Backend (31 tests):** JUnit 5 + Mockito unit tests, and integration tests with the real database and MockMvc.
SQL Server must be running and `DB_PASSWORD` must be set.

```bash
cd backend
mvnw test
```

| Test class | What it tests |
|---|---|
| `PaymentServiceImplTest` | The two payment implementations and their different rules |
| `ProductServiceTest` | Product rules: owner of the product, status, forbidden role, not found |
| `OrderServiceTest` | Valid purchase, insufficient inventory, not found, payment implementation selection |
| `PurchaseTransactionIntegrationTest` | Real COMMIT and ROLLBACK in SQL Server (no partial data) |
| `ApiSecurityAndValidationIntegrationTest` | 401, 403, 400 with field errors, 404, owner check |

The tests do not leave data in the database (the successful purchase test runs in a test transaction that is rolled back).

**Frontend (29 tests):** Vitest + React Testing Library. No server is needed (the API is mocked).

```bash
cd frontend
npm test
```

| Test file | What it tests |
|---|---|
| `validators.test.ts` | All the frontend validation rules |
| `api.test.ts` | API error handling (409, 400 with field errors, server not running) |
| `LoginPage.test.tsx` | Required fields and wrong password message |
| `ProductFormModal.test.tsx` | Product form validation, valid request, backend error message |
| `CheckoutPage.test.tsx` | Total, stock warning, payment validation, COMMIT and ROLLBACK messages |

Manual testing evidence (Swagger and UI screenshots) is in `Quiz4 - Testing evidence/` and `screenshots/`.

## 17. Project Structure

```text
ECommerceTransactionalWebApp/
├── backend/                     Spring Boot REST API
│   ├── pom.xml, mvnw
│   └── src/
│       ├── main/java/com/example/ecommerce/
│       │   ├── controller/      REST controllers
│       │   ├── service/         business rules, transactions, PaymentService + 2 implementations
│       │   ├── repository/      Spring Data JPA repositories
│       │   ├── model/           JPA entities
│       │   ├── dto/             request/response records with validation
│       │   ├── exception/       custom exceptions + GlobalExceptionHandler
│       │   ├── security/        Spring Security configuration
│       │   └── config/          Swagger configuration
│       ├── main/resources/application.properties
│       └── test/                backend tests
├── frontend/                    Vite + React + TypeScript
│   └── src/
│       ├── components/          navbar, protected route, forms, invoice card
│       ├── pages/               login, products, checkout, orders, vendors, customers
│       ├── services/            api.ts (calls to the REST API)
│       ├── types/               TypeScript types
│       ├── hooks/               useAuth, useCart
│       ├── validation/          frontend validation
│       └── App.tsx              routes
├── database/                    SQL Server scripts
├── screenshots/                 screenshots of the application
├── docs/                        conceptual and logical schema
├── presentation/                project presentation slides (PDF)
├── Quiz1 - Database completion/ Quiz 1 deliverable
├── Quiz4 - Testing evidence/    testing evidence (Swagger and UI)
└── README.md
```

## 18. Known Limitations

- HTTP Basic sends the credentials in every request. It is fine for a local project, but a real store
  would use HTTPS and tokens (for example JWT).
- The shopping cart is kept in memory in React: if the page is reloaded, the cart is empty.
- Payments are simulated: the card and bank data are only validated, no real payment provider is used.
- Customers cannot register themselves or add new addresses from the UI (the admin creates customers;
  the sample data has the addresses).
- An order cannot be cancelled or shipped from the UI (the status stays PAID).
- The backend integration tests need the SQL Server database with the sample data.
