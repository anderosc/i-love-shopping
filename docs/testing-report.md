# Testing report

## Scope

This report describes the automated and manual testing done for the online store, admin features, and security features.

## Automated tests

The project has backend tests for important parts of the application, including:

- Review validation and sorting
- Data encryption and decryption
- Refresh token handling
- Product validation
- Product service logic

Run the tests with:

```bash
cd backend
./mvnw test
```
## User-flow testing checklist

- User registration and login
- Google login
- Adding, updating, and removing items from the cart
- Checkout as a guest and logged-in user
- Order confirmation and status tracking
- Admin product management and bulk import
- Review submission and moderation

## Security testing checklist

- Enabling and checking 2FA
- Two-factor login flow
- Refresh token rotation
- Admin access restrictions
- Encryption of sensitive data

## Manual testing

Manual testing is used to check the website interface and complete user flows.

This is especially important for checkout, registration, and admin features.

## Result

The project has automated tests for important backend logic and a clear list of manual tests.

The next steps are performance testing and load testing in an environment similar to production.