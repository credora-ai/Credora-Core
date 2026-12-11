# API examples

These responses were captured after seeding the development database. Audit timestamps and due dates are examples from that seed run. The same paths can be used after reseeding.

Collections support zero-based `page`, `size` from 1 to 100 and an allowlisted `sort=field,asc|desc`. The table in the [README](../README.md#api-reference) lists the available filters. Swagger UI provides each operation’s sort fields, default order, enum values and full response schema.

Invalid parameters produce `400`. A missing detail or parent record produces `404`. Unexpected errors produce `500`. Error responses use `application/problem+json`. For example, `GET /api/v1/users` with no identifiers returns:

```json
{"type":"about:blank","title":"Bad Request","status":400,"detail":"Provide at least one customer identifier.","instance":"/api/v1/users","code":"INVALID_SEARCH_CRITERIA"}
```

## Search customers

Find a customer by exact, case-sensitive identifiers. Supply at least one. All supplied identifiers must match the same customer. Sort fields are id, username. Defaults to id asc.

`GET /api/v1/users?nationalId=SIM-0001&size=1`

```json
{
  "items": [
    {
      "id": 1,
      "firstName": "Avery",
      "lastName": "Alder",
      "nationalId": "SIM-0001",
      "username": "customer01",
      "mobile": "+12025550101",
      "email": "customer01@example.test",
      "status": "ACTIVE",
      "createdAt": "2025-12-11T14:22:59.132078Z",
      "updatedAt": "2026-12-10T14:22:59.132078Z"
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 1,
  "totalPages": 1
}
```

## Get a customer

Get a customer by Credora user ID.

`GET /api/v1/users/1`

```json
{
  "id": 1,
  "firstName": "Avery",
  "lastName": "Alder",
  "nationalId": "SIM-0001",
  "username": "customer01",
  "mobile": "+12025550101",
  "email": "customer01@example.test",
  "status": "ACTIVE",
  "createdAt": "2025-12-11T14:22:59.132078Z",
  "updatedAt": "2026-12-10T14:22:59.132078Z"
}
```

## List a customer’s credit facilities

List credit facilities for an existing customer with purchase credit and installment debt totals. Sort fields are id, activatedAt, allocatedAmount, availableAmount, status. Defaults to id asc.

`GET /api/v1/users/1/credits?status=ACTIVE&size=1`

```json
{
  "items": [
    {
      "id": 1,
      "userId": 1,
      "financierId": 1,
      "creditApplicationId": 1,
      "allocatedAmount": 1000.0,
      "availableAmount": 0.0,
      "activatedAt": "2026-09-02T14:22:59.132078Z",
      "status": "ACTIVE",
      "createdAt": "2026-09-02T14:22:59.132078Z",
      "updatedAt": "2026-12-10T14:22:59.132078Z",
      "spentAmount": 1000.0,
      "totalInstallmentAmount": 1000.0,
      "totalRepaidAmount": 150.0,
      "outstandingDebt": 850.0,
      "overdueDebt": 150.0
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 2,
  "totalPages": 2
}
```

## Get a credit facility

Get a facility and its allocated, available and spent credit, principal, repaid amount, outstanding debt and overdue debt.

`GET /api/v1/credits/1`

```json
{
  "id": 1,
  "userId": 1,
  "financierId": 1,
  "creditApplicationId": 1,
  "allocatedAmount": 1000.0,
  "availableAmount": 0.0,
  "activatedAt": "2026-09-02T14:22:59.132078Z",
  "status": "ACTIVE",
  "createdAt": "2026-09-02T14:22:59.132078Z",
  "updatedAt": "2026-12-10T14:22:59.132078Z",
  "spentAmount": 1000.0,
  "totalInstallmentAmount": 1000.0,
  "totalRepaidAmount": 150.0,
  "outstandingDebt": 850.0,
  "overdueDebt": 150.0
}
```

## Get a credit application

Get the application decision and rejection reason when applicable.

`GET /api/v1/credit-applications/61`

```json
{
  "id": 61,
  "userId": 1,
  "financierId": 1,
  "requestedAmount": 1110.0,
  "installmentCount": 10,
  "status": "REJECTED",
  "rejectionReason": "Requested amount exceeds the simulation affordability limit",
  "createdAt": "2026-08-13T14:22:59.132078Z",
  "updatedAt": "2026-08-28T14:22:59.132078Z"
}
```

## List a facility’s installments

List a facility’s installment schedule and each installment’s remaining amount and live overdue flag. Sort fields are installmentNumber, dueDate, amount, paidAmount, status, id. Defaults to installmentNumber asc.

`GET /api/v1/credits/1/installments?status=PARTIALLY_PAID&size=1`

```json
{
  "items": [
    {
      "id": 102,
      "creditFacilityId": 1,
      "installmentNumber": 2,
      "amount": 100.0,
      "paidAmount": 50.0,
      "dueDate": "2026-11-06",
      "status": "PARTIALLY_PAID",
      "createdAt": "2026-09-02T14:22:59.132078Z",
      "updatedAt": "2026-12-10T14:22:59.132078Z",
      "remainingAmount": 50.0,
      "overdue": true
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 1,
  "totalPages": 1
}
```

## List overdue installments

List installments with a positive balance and due dates before today in UTC. Sort fields are dueDate, amount, paidAmount, status, id. Defaults to dueDate asc.

`GET /api/v1/users/1/installments/overdue?sort=dueDate,asc&size=1`

```json
{
  "items": [
    {
      "id": 102,
      "creditFacilityId": 1,
      "installmentNumber": 2,
      "amount": 100.0,
      "paidAmount": 50.0,
      "dueDate": "2026-11-06",
      "status": "PARTIALLY_PAID",
      "createdAt": "2026-09-02T14:22:59.132078Z",
      "updatedAt": "2026-12-10T14:22:59.132078Z",
      "remainingAmount": 50.0,
      "overdue": true
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 2,
  "totalPages": 2
}
```

## Get the next upcoming unpaid installment

Get the earliest installment with a positive remaining amount due today or later in UTC. A tie is resolved by installment ID.

`GET /api/v1/users/1/installments/next`

```json
{
  "id": 104,
  "creditFacilityId": 1,
  "installmentNumber": 4,
  "amount": 100.0,
  "paidAmount": 0.0,
  "dueDate": "2027-01-05",
  "status": "UNPAID",
  "createdAt": "2026-09-02T14:22:59.132078Z",
  "updatedAt": "2026-12-10T14:22:59.132078Z",
  "remainingAmount": 100.0,
  "overdue": false
}
```

An existing customer without an upcoming unpaid installment, such as user 50, receives `204 No Content`.

## Get a cash wallet

Get the cash wallet balance for a customer.

`GET /api/v1/users/1/wallet`

```json
{
  "id": 1,
  "userId": 1,
  "balance": 1000.0,
  "createdAt": "2025-12-11T14:22:59.132078Z",
  "updatedAt": "2026-12-10T14:22:59.132078Z"
}
```

## List wallet transactions

List all wallet activity by default, including failed and pending transactions. Sort fields are createdAt, amount, type, status, id. Defaults to createdAt desc.

`GET /api/v1/users/1/wallet/transactions?type=DEBIT&status=SUCCESSFUL&size=1`

```json
{
  "items": [
    {
      "id": 101011,
      "walletId": 1,
      "amount": 100.0,
      "type": "DEBIT",
      "status": "SUCCESSFUL",
      "referenceId": "PAY-101-1",
      "description": "Installment repayment",
      "paymentId": 1011,
      "createdAt": "2026-12-01T14:22:59.132078Z",
      "updatedAt": "2026-12-01T14:22:59.132078Z"
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 2,
  "totalPages": 2
}
```

## Get a payment attempt

Get a payment attempt with its status, method and recorded failure reason.

`GET /api/v1/payments/1022`

```json
{
  "id": 1022,
  "installmentId": 102,
  "amount": 100.0,
  "method": "WALLET",
  "status": "FAILED",
  "referenceNumber": "PAY-102-2",
  "failureReason": "Insufficient wallet funds",
  "paidAt": null,
  "createdAt": "2026-11-16T14:22:59.132078Z",
  "updatedAt": "2026-12-10T14:22:59.132078Z"
}
```

## List customer payment attempts

List installment payment attempts associated with an existing customer. Sort fields are createdAt, paidAt, amount, status, method, id. Defaults to createdAt desc.

`GET /api/v1/users/1/payments?status=FAILED&method=WALLET&size=1`

```json
{
  "items": [
    {
      "id": 1022,
      "installmentId": 102,
      "amount": 100.0,
      "method": "WALLET",
      "status": "FAILED",
      "referenceNumber": "PAY-102-2",
      "failureReason": "Insufficient wallet funds",
      "paidAt": null,
      "createdAt": "2026-11-16T14:22:59.132078Z",
      "updatedAt": "2026-12-10T14:22:59.132078Z"
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 2,
  "totalPages": 2
}
```

## Search merchants

Search merchants by literal name substring, exact category or status. Text matching is case-insensitive. Sort fields are id, name, category, status, code. Defaults to id asc.

`GET /api/v1/merchants?name=aurora&category=ELECTRONICS&status=ACTIVE&size=1`

```json
{
  "items": [
    {
      "id": 1,
      "name": "Aurora Electronics",
      "code": "M001",
      "category": "ELECTRONICS",
      "address": "1 Example Way, Fictional City",
      "status": "ACTIVE",
      "createdAt": "2026-12-11T14:22:59.132078Z",
      "updatedAt": "2026-12-11T14:22:59.132078Z"
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 1,
  "totalPages": 1
}
```

## Get a merchant

Get a merchant’s name, category, address and contract status.

`GET /api/v1/merchants/1`

```json
{
  "id": 1,
  "name": "Aurora Electronics",
  "code": "M001",
  "category": "ELECTRONICS",
  "address": "1 Example Way, Fictional City",
  "status": "ACTIVE",
  "createdAt": "2026-12-11T14:22:59.132078Z",
  "updatedAt": "2026-12-11T14:22:59.132078Z"
}
```

## List customer purchases

List a customer’s purchase records across all credit facilities. Sort fields are createdAt, purchasedAt, amount, status, id. Defaults to createdAt desc.

`GET /api/v1/users/1/purchases?status=COMPLETED&merchantId=1&size=1`

```json
{
  "items": [
    {
      "id": 11,
      "creditFacilityId": 1,
      "merchantId": 1,
      "amount": 400.0,
      "referenceNumber": "PUR-1-1",
      "status": "COMPLETED",
      "purchasedAt": "2026-11-22T14:22:59.132078Z",
      "createdAt": "2026-11-22T14:22:59.132078Z",
      "updatedAt": "2026-12-10T14:22:59.132078Z"
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 1,
  "totalPages": 1
}
```

## Get a purchase

Get a purchase record and its merchant, credit facility, amount and status.

`GET /api/v1/purchases/11`

```json
{
  "id": 11,
  "creditFacilityId": 1,
  "merchantId": 1,
  "amount": 400.0,
  "referenceNumber": "PUR-1-1",
  "status": "COMPLETED",
  "purchasedAt": "2026-11-22T14:22:59.132078Z",
  "createdAt": "2026-11-22T14:22:59.132078Z",
  "updatedAt": "2026-12-10T14:22:59.132078Z"
}
```

## List financiers

List financial providers and optionally filter by provider status. Sort fields are id, name, code, status. Defaults to id asc.

`GET /api/v1/financiers?status=INACTIVE&size=1`

```json
{
  "items": [
    {
      "id": 5,
      "name": "Old Mill Funding",
      "code": "OMF",
      "status": "INACTIVE",
      "createdAt": "2026-12-11T14:22:59.132078Z",
      "updatedAt": "2026-12-11T14:22:59.132078Z"
    }
  ],
  "page": 0,
  "size": 1,
  "totalElements": 1,
  "totalPages": 1
}
```
