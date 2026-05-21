# Banking Platform - Testing & API Documentation

## Service Ports & Swagger UI

All services expose OpenAPI (Swagger) documentation via SpringDoc-OpenAPI.

| Service | Port | Swagger UI |
|---------|------|-----------|
| API Gateway | 8087 | http://localhost:8087/swagger-ui.html |
| Auth Service | 8080 | http://localhost:8080/swagger-ui.html |
| Customer Service | 8081 | http://localhost:8081/swagger-ui.html |
| Account Service | 8082 | http://localhost:8082/swagger-ui.html |
| Payment Service | 8083 | http://localhost:8083/swagger-ui.html |
| Fraud Service | 8084 | (internal) |
| Notification Service | 8085 | (internal) |
| Audit Service | 8086 | (internal) |

## API Endpoints

### 1. Create Customer

Create a customer account.

```bash
curl -X POST http://localhost:8081/api/customers \
  -H 'Content-Type: application/json' \
  -d '{
    "firstName": "Amit",
    "lastName": "Gurav",
    "email": "amit@test.com",
    "mobile": "9876543210"
  }'
```

**Response:**
```json
{
  "id": 1,
  "firstName": "Amit",
  "lastName": "Gurav",
  "email": "amit@test.com",
  "mobile": "9876543210"
}
```

### 2. Create Account (From)

Create the first account with sufficient balance.

```bash
curl -X POST http://localhost:8082/api/accounts \
  -H 'Content-Type: application/json' \
  -d '{
    "customerId": 1,
    "accountType": "SAVINGS",
    "balance": 50000
  }'
```

**Response:**
```json
{
  "id": 1,
  "customerId": 1,
  "accountNumber": "123456789012345",
  "balance": 50000,
  "accountType": "SAVINGS"
}
```

### 3. Create Account (To)

Create a second account for the transfer destination.

```bash
curl -X POST http://localhost:8082/api/accounts \
  -H 'Content-Type: application/json' \
  -d '{
    "customerId": 1,
    "accountType": "CURRENT",
    "balance": 10000
  }'
```

**Response:**
```json
{
  "id": 2,
  "customerId": 1,
  "accountNumber": "987654321098765",
  "balance": 10000,
  "accountType": "CURRENT"
}
```

### 4. Transfer Funds (Payment Service)

Perform a funds transfer from account 1 to account 2. The payment service validates both accounts exist via OpenFeign before processing.

**Without JWT (for testing)**

```bash
curl -X POST http://localhost:8083/api/payments/transfer \
  -H 'Content-Type: application/json' \
  -d '{
    "fromAccountId": 1,
    "toAccountId": 2,
    "amount": 5000
  }'
```

**With Idempotency Key (prevents duplicate processing)**

```bash
curl -X POST http://localhost:8083/api/payments/transfer \
  -H 'Content-Type: application/json' \
  -H 'Idempotency-Key: txn-12345-unique' \
  -d '{
    "fromAccountId": 1,
    "toAccountId": 2,
    "amount": 5000
  }'
```

**Response:**
```json
{
  "transactionId": "TXN-550e8400-e29b-41d4-a716-446655440000",
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 5000,
  "status": "COMPLETED"
}
```

### 5. Get Payment Transaction

Retrieve payment transaction details.

```bash
curl http://localhost:8083/api/payments/TXN-550e8400-e29b-41d4-a716-446655440000
```

**Response:**
```json
{
  "transactionId": "TXN-550e8400-e29b-41d4-a716-446655440000",
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 5000,
  "status": "COMPLETED"
}
```

### 6. Get Account Balance

Check account balance.

```bash
curl http://localhost:8082/api/accounts/1/balance
```

**Response:**
```json
{
  "accountId": 1,
  "balance": 45000
}
```

## Event-Driven Architecture Test Flow

When a payment is processed, the following Kafka-driven events occur:

```
Payment Service
      ↓
Publishes: payment-events
      ↓
┌─────────────────────────────────┐
│                                 │
Fraud Service            Audit Service
   Consumes                 Consumes
payment-events         payment-events
      ↓                      ↓
  Validates          Stores immutable
  Publishes:            audit log
fraud-events        (MongoDB)
      ↓
Notification Service
   Consumes
 fraud-events
      ↓
  Logs notification
   (MongoDB)
```

### Verify Audit Log (MongoDB)

```bash
docker exec banking-platform-mongodb-1 mongosh --eval "
  db.getSiblingDB('audit_db').audits.find().pretty()
"
```

**Sample Output:**
```json
{
  "_id": ObjectId("..."),
  "transactionId": "TXN-550e8400-e29b-41d4-a716-446655440000",
  "fromAccountId": 1,
  "toAccountId": 2,
  "amount": 5000,
  "status": "COMPLETED"
}
```

### Verify Notification Log (MongoDB)

```bash
docker exec banking-platform-mongodb-1 mongosh --eval "
  db.getSiblingDB('notification_db').notifications.find().pretty()
"
```

**Sample Output:**
```json
{
  "_id": ObjectId("..."),
  "transactionId": "TXN-550e8400-e29b-41d4-a716-446655440000",
  "fraudStatus": "CLEAR",
  "message": "Notification sent for transaction TXN-... with status CLEAR"
}
```

## API Gateway (JWT Routing)

The API Gateway (port 8087) routes requests to appropriate services:

| Path Pattern | Routes To | Auth |
|---|---|---|
| `/api/auth/**` | Auth Service (8080) | None |
| `/api/customers/**` | Customer Service (8081) | None |
| `/api/accounts/**` | Account Service (8082) | None |
| `/api/payments/**` | Payment Service (8083) | JWT Required |

### Route through Gateway (No JWT Required for Now)

```bash
# Create customer via gateway
curl -X POST http://localhost:8087/api/customers \
  -H 'Content-Type: application/json' \
  -d '{
    "firstName": "John",
    "lastName": "Doe",
    "email": "john@test.com",
    "mobile": "9876543211"
  }'
```

## Using HTTPie (Alternative to curl)

HTTPie provides better formatting and simpler syntax:

```bash
# Install: brew install httpie (macOS) or apt-get install httpie (Linux)

# Create customer
http POST http://localhost:8081/api/customers \
  firstName=Amit \
  lastName=Gurav \
  email=amit@test.com \
  mobile=9876543210

# Create account
http POST http://localhost:8082/api/accounts \
  customerId=1 \
  accountType=SAVINGS \
  balance=50000

# Transfer funds
http POST http://localhost:8083/api/payments/transfer \
  fromAccountId=1 \
  toAccountId=2 \
  amount=5000

# Get balance
http GET http://localhost:8082/api/accounts/1/balance
```

## Docker Compose Commands

```bash
# Start all services
docker-compose up -d --build

# View logs
docker-compose logs -f [service-name]

# Example: View payment service logs
docker-compose logs -f payment-service

# Stop all services
docker-compose down

# Stop and remove volumes (clean state)
docker-compose down -v

# Check service status
docker-compose ps
```

## Database Inspection

### PostgreSQL Services

```bash
# Customer DB
docker exec banking-platform-postgres-customer-1 psql -U admin -d customer_db -c "SELECT * FROM customers;"

# Account DB
docker exec banking-platform-postgres-account-1 psql -U admin -d account_db -c "SELECT * FROM accounts;"

# Payment DB
docker exec banking-platform-postgres-payment-1 psql -U admin -d payment_db -c "SELECT * FROM payments;"

# Fraud DB
docker exec banking-platform-postgres-fraud-1 psql -U admin -d fraud_db -c "SELECT * FROM fraud_records;"
```

### MongoDB Collections

```bash
# Audit logs
docker exec banking-platform-mongodb-1 mongosh --eval "db.getSiblingDB('audit_db').audits.find().pretty()"

# Notifications
docker exec banking-platform-mongodb-1 mongosh --eval "db.getSiblingDB('notification_db').notifications.find().pretty()"
```

### Kafka Topics

```bash
# List topics
docker exec banking-platform-kafka-1 kafka-topics --list --bootstrap-server kafka:9092

# Consume from payment-events
docker exec banking-platform-kafka-1 kafka-console-consumer --bootstrap-server kafka:9092 --topic payment-events --from-beginning

# Consume from fraud-events
docker exec banking-platform-kafka-1 kafka-console-consumer --bootstrap-server kafka:9092 --topic fraud-events --from-beginning
```

## Full End-to-End Test Script

```bash
#!/bin/bash

echo "1. Creating customer..."
CUSTOMER=$(curl -s -X POST http://localhost:8081/api/customers \
  -H 'Content-Type: application/json' \
  -d '{"firstName":"Test","lastName":"User","email":"test@example.com","mobile":"1234567890"}')
CUSTOMER_ID=$(echo $CUSTOMER | jq -r '.id')
echo "Customer ID: $CUSTOMER_ID"

echo "2. Creating from account..."
FROM_ACCOUNT=$(curl -s -X POST http://localhost:8082/api/accounts \
  -H 'Content-Type: application/json' \
  -d "{\"customerId\":$CUSTOMER_ID,\"accountType\":\"SAVINGS\",\"balance\":50000}")
FROM_ID=$(echo $FROM_ACCOUNT | jq -r '.id')
echo "From Account ID: $FROM_ID"

echo "3. Creating to account..."
TO_ACCOUNT=$(curl -s -X POST http://localhost:8082/api/accounts \
  -H 'Content-Type: application/json' \
  -d "{\"customerId\":$CUSTOMER_ID,\"accountType\":\"CURRENT\",\"balance\":10000}")
TO_ID=$(echo $TO_ACCOUNT | jq -r '.id')
echo "To Account ID: $TO_ID"

echo "4. Transferring funds..."
TRANSFER=$(curl -s -X POST http://localhost:8083/api/payments/transfer \
  -H 'Content-Type: application/json' \
  -d "{\"fromAccountId\":$FROM_ID,\"toAccountId\":$TO_ID,\"amount\":5000}")
TXN_ID=$(echo $TRANSFER | jq -r '.transactionId')
echo "Transaction ID: $TXN_ID"

echo "5. Checking balances..."
FROM_BALANCE=$(curl -s http://localhost:8082/api/accounts/$FROM_ID/balance | jq '.balance')
TO_BALANCE=$(curl -s http://localhost:8082/api/accounts/$TO_ID/balance | jq '.balance')
echo "From Account Balance: $FROM_BALANCE"
echo "To Account Balance: $TO_BALANCE"

echo ""
echo "✅ Full flow completed!"
echo "Transaction: $TXN_ID"
echo "Check audit logs and notifications in MongoDB for event flow"
```

## JWT Authentication (Future Implementation)

The API Gateway includes JWT validation for payment routes. To authenticate:

```bash
# 1. Get JWT token from auth-service (implement login endpoint)
TOKEN=$(curl -s -X POST http://localhost:8080/api/auth/login \
  -H 'Content-Type: application/json' \
  -d '{"username":"user","password":"pass"}' | jq -r '.token')

# 2. Use token to call payment service through gateway
curl -X POST http://localhost:8087/api/payments/transfer \
  -H 'Content-Type: application/json' \
  -H "Authorization: Bearer $TOKEN" \
  -d '{
    "fromAccountId": 1,
    "toAccountId": 2,
    "amount": 5000
  }'
```

## Troubleshooting

### Service won't start
```bash
# Check logs
docker-compose logs [service-name]

# Ensure ports are not in use
lsof -i :8081  # Check specific port
```

### Database connection errors
```bash
# Verify database is running
docker-compose ps

# Reset databases
docker-compose down -v
docker-compose up -d
```

### Kafka not receiving events
```bash
# Check Kafka is running
docker-compose ps | grep kafka

# Test Kafka connectivity
docker exec banking-platform-kafka-1 kafka-broker-api-versions --bootstrap-server kafka:9092
```

## Architecture Highlights

✅ **Microservices**: 8 independent services with dedicated databases  
✅ **Event-Driven**: Kafka pub/sub for async payment processing  
✅ **OpenFeign**: Service-to-service REST calls (account validation)  
✅ **Multi-DB**: PostgreSQL for transactional services, MongoDB for audit/notifications  
✅ **API Gateway**: Central entry point with JWT routing  
✅ **Idempotency**: Prevents duplicate transactions  
✅ **Audit Trail**: Immutable event logs for compliance  
✅ **OpenAPI**: Swagger UI for API documentation on every service
