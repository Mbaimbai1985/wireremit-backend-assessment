 Forex Rate Aggregator Service

A robust backend service for Wiremit that aggregates forex rates from multiple public APIs, calculates averages with markup, and provides authenticated access to current and historical rates.

 Features

- **Multi-source Rate Aggregation**: Fetches rates from multiple public APIs for accuracy
- **JWT Authentication**: Secure user registration and login system
- **Email Verification**: SMTP-based email verification for new user registrations
- **Password Reset**: Secure forgot password functionality via email
- **Rate Calculation**: Automatic averaging with configurable markup (default 10%)
- **Persistent Storage**: H2 (development) / PostgreSQL (production) database
- **Scheduled Refresh**: Automatic rate updates every hour
- **Historical Data**: Access to historical rates with flexible time ranges
- **Email Templates**: Beautiful HTML email templates with Thymeleaf
- **Error Resilience**: Comprehensive error handling and graceful failures
- **RESTful API**: Well-documented endpoints with proper HTTP status codes

##  Architecture

### Component Structure
```
┌─────────────────┐    ┌──────────────────┐    ┌─────────────────┐
│   Controllers   │───▶│     Services     │───▶│  Repositories   │
│                 │    │                  │    │                 │
│ • AuthController│    │ • AuthService    │    │ • UserRepository│
│ • RateController│    │ • ForexRateService│    │ • RateRepository│
└─────────────────┘    │ • ExtAPIService  │    └─────────────────┘
                       └──────────────────┘             │
                                │                       │
                       ┌──────────────────┐    ┌─────────────────┐
                       │  External APIs   │    │    Database     │
                       │                  │    │                 │
                       │ • ExchangeRate   │    │ • Users Table   │
                       │ • Fixer.io       │    │ • Rates Table   │
                       │ • CurrencyAPI    │    └─────────────────┘
                       └──────────────────┘
```

### Data Flow
1. **Authentication**: Users register/login to receive JWT tokens
2. **Rate Requests**: Authenticated users request current/historical rates
3. **Rate Aggregation**: System fetches from multiple APIs concurrently
4. **Rate Calculation**: Averages successful responses and applies markup
5. **Persistence**: Stores calculated rates with metadata and timestamps
6. **Response**: Returns formatted rate data to clients

##  Technology Stack

- **Framework**: Spring Boot 3.2.0
- **Security**: Spring Security + JWT
- **Database**: H2 (dev), PostgreSQL (prod)
- **HTTP Client**: Spring WebFlux WebClient
- **Build Tool**: Maven
- **Java Version**: 17

##  Supported Currency Pairs

- USD-GBP (US Dollar to British Pound)
- USD-ZAR (US Dollar to South African Rand)
- ZAR-GBP (South African Rand to British Pound)

##  Quick Start

### Prerequisites
- Java 17 or higher
- Maven 3.6+
- Git

### Running Locally

1. **Clone the repository**
   ```bash
   git clone <repository-url>
   cd forex-rate-aggregator
   ```

2. **Build the project**
   ```bash
   ./mvnw clean install
   ```

3. **Run the application**
   ```bash
   ./mvnw spring-boot:run
   ```

4. **Access the application**
   - API Base URL: `http://localhost:8080/api`
   - H2 Console: `http://localhost:8080/api/h2-console`
   - Health Check: `http://localhost:8080/api/health`

### Docker Deployment

1. **Build Docker image**
   ```bash
   docker build -t forex-rate-aggregator .
   ```

2. **Run with Docker**
   ```bash
   docker run -p 8080:8080 forex-rate-aggregator
   ```

### Production Deployment

1. **Set environment variables**
   ```bash
   export DATABASE_URL=jdbc:postgresql://localhost:5432/forexdb
   export DATABASE_USER=forex_user
   export DATABASE_PASSWORD=secure_password
   export JWT_SECRET=your_super_secure_jwt_secret_key
   ```

2. **Run with production profile**
   ```bash
   java -jar target/forex-rate-aggregator-1.0.0.jar --spring.profiles.active=prod
   ```

##  Authentication Flow

### 1. User Registration
```bash
POST /api/auth/signup
Content-Type: application/json

{
  "username": "john_doe",
  "email": "john@example.com",
  "password": "secure123"
}
```

### 2. User Login
```bash
POST /api/auth/login
Content-Type: application/json

{
  "username": "john_doe",
  "password": "secure123"
}
```

**Response:**
```json
{
  "success": true,
  "message": "User logged in successfully",
  "data": {
    "token": "eyJhbGciOiJIUzI1NiJ9...",
    "type": "Bearer",
    "username": "john_doe",
    "email": "john@example.com"
  }
}
```

### 3. Email Verification
After signup, check your email and verify:
```bash
# Email verification (click link in email or use token)
GET /api/auth/verify-email?token=your-verification-token
```

### 4. Forgot Password
```bash
# Request password reset
curl -X POST http://localhost:8080/api/auth/forgot-password \
  -H "Content-Type: application/json" \
  -d '{
    "email": "john@example.com"
  }'

# Reset password with token from email
curl -X POST http://localhost:8080/api/auth/reset-password \
  -H "Content-Type: application/json" \
  -d '{
    "token": "your-reset-token",
    "newPassword": "newSecurePassword123",
    "confirmPassword": "newSecurePassword123"
  }'
```

### 5. Authenticated Requests
Include the JWT token in all subsequent requests:
```bash
Authorization: Bearer eyJhbGciOiJIUzI1NiJ9...
```

##  API Endpoints

### Authentication Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| POST | `/api/auth/signup` | Register new user | No |
| POST | `/api/auth/login` | Login user | No |
| GET | `/api/auth/verify-email` | Verify email address | No |
| POST | `/api/auth/forgot-password` | Request password reset | No |
| POST | `/api/auth/reset-password` | Reset password with token | No |
| POST | `/api/auth/resend-verification` | Resend verification email | No |
| GET | `/api/auth/health` | Auth service health | No |

### Rate Endpoints

| Method | Endpoint | Description | Auth Required |
|--------|----------|-------------|---------------|
| GET | `/api/rates` | Get all latest rates | Yes |
| GET | `/api/rates/{currency}` | Get rate for specific currency | Yes |
| GET | `/api/historical/rates` | Get historical rates | Yes |
| GET | `/api/historical/rates/{currency}` | Get historical rates for currency | Yes |
| POST | `/api/rates/refresh` | Manually refresh rates | Admin only |
| GET | `/api/currencies` | Get supported currencies | Yes |

### Example Requests

**Get All Latest Rates:**
```bash
curl -H "Authorization: Bearer YOUR_TOKEN" \
     http://localhost:8080/api/rates
```

**Get Rate for USD:**
```bash
curl -H "Authorization: Bearer YOUR_TOKEN" \
     http://localhost:8080/api/rates/USD
```

**Get Historical Rates (last 24 hours):**
```bash
curl -H "Authorization: Bearer YOUR_TOKEN" \
     "http://localhost:8080/api/historical/rates?hours=24"
```

##  Rate Aggregation Logic

### Process Flow
1. **Concurrent API Calls**: Fetch rates from all enabled APIs simultaneously
2. **Error Handling**: Continue with successful responses if some APIs fail
3. **Average Calculation**: Calculate mean of successful rate responses
4. **Markup Application**: Add configurable markup percentage (default 10%)
5. **Persistence**: Store with timestamp and source data for audit

### Configuration
```yaml
app:
  forex:
    markup: 0.10  # 10% markup
    refresh-interval: 3600000  # 1 hour in milliseconds
    apis:
      exchangerate-api:
        enabled: true
      fixer:
        enabled: false  # Requires API key
      currencyapi:
        enabled: false  # Requires API key
```

##  Email Configuration

### SMTP Setup

Configure email settings for verification and password reset:

```yaml
spring:
  mail:
    host: smtp.gmail.com
    port: 587
    username: ${SMTP_USERNAME}
    password: ${SMTP_PASSWORD}
    properties:
      mail:
        smtp:
          auth: true
          starttls:
            enable: true

app:
  email:
    from: ${EMAIL_FROM:noreply@wiremit.com}
    verification:
      url: ${EMAIL_VERIFICATION_URL:http://localhost:8080/api/auth/verify-email}
      token-expiry-hours: 24
    password-reset:
      url: ${PASSWORD_RESET_URL:http://localhost:8080/api/auth/reset-password}
      token-expiry-hours: 1
```

### Environment Variables

```bash
# Email Configuration
export SMTP_HOST=smtp.gmail.com
export SMTP_PORT=587
export SMTP_USERNAME=your-email@gmail.com
export SMTP_PASSWORD=your-app-password
export EMAIL_FROM=noreply@wiremit.com

# Email URLs (production)
export EMAIL_VERIFICATION_URL=https://yourdomain.com/api/auth/verify-email
export PASSWORD_RESET_URL=https://yourdomain.com/api/auth/reset-password
```

### Gmail Setup

1. Enable 2-Factor Authentication
2. Generate App-Specific Password
3. Use the app password in `SMTP_PASSWORD`

## 📊 Database Schema

### Users Table
```sql
CREATE TABLE users (
    id BIGINT PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    email VARCHAR(100) UNIQUE NOT NULL,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(20) DEFAULT 'USER',
    enabled BOOLEAN DEFAULT TRUE,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
```

### Forex Rates Table
```sql
CREATE TABLE forex_rates (
    id BIGINT PRIMARY KEY,
    currency_pair VARCHAR(10) NOT NULL,
    rate DECIMAL(19,6) NOT NULL,
    average_rate DECIMAL(19,6) NOT NULL,
    markup_rate DECIMAL(19,6) NOT NULL,
    timestamp TIMESTAMP NOT NULL,
    source_rates TEXT,
    INDEX idx_currency_pair_timestamp (currency_pair, timestamp)
);
```

## Security Considerations

### Authentication & Authorization
- **JWT Tokens**: Stateless authentication with configurable expiration
- **Password Encryption**: BCrypt hashing for secure password storage
- **Role-Based Access**: USER and ADMIN roles with different permissions
- **CORS Configuration**: Configurable cross-origin resource sharing

### API Security
- **Input Validation**: Comprehensive request validation with detailed error messages
- **Rate Limiting**: Configurable refresh intervals to prevent abuse
- **Error Handling**: Secure error responses without sensitive information exposure

### Data Protection
- **Sensitive Data**: Environment variables for secrets and API keys
- **Database Security**: Parameterized queries prevent SQL injection
- **Audit Trail**: Complete source data tracking for rate calculations

##  Error Resilience

### Graceful Failures
- **External API Failures**: Continue with available data if some APIs fail
- **Circuit Breaker Pattern**: Timeout and retry logic for external calls
- **Database Fallback**: Serve cached data during database issues
- **Validation Errors**: Detailed field-level validation messages

### Monitoring & Logging
- **Structured Logging**: JSON format with correlation IDs
- **Health Checks**: Endpoint monitoring for service status
- **Metrics Collection**: Rate aggregation success/failure metrics
- **Error Tracking**: Comprehensive exception handling and reporting

##  Performance Optimizations

### Efficient Operations
- **Concurrent API Calls**: Parallel external API requests
- **Database Indexing**: Optimized queries for rate retrieval
- **Connection Pooling**: Efficient database connection management
- **Caching Strategy**: In-memory caching for frequently accessed data

### Scalability Features
- **Stateless Design**: Horizontal scaling capability
- **Async Processing**: Non-blocking I/O for external API calls
- **Configurable Timeouts**: Adjustable for different deployment environments
- **Resource Management**: Proper cleanup and resource disposal

## Scaling for More Currency Pairs

### Adding New Currencies
1. **Update Configuration**: Add new pairs to `CURRENCY_PAIRS` constant
2. **API Support**: Ensure external APIs support the new currencies
3. **Database Migration**: No schema changes required
4. **Rate Calculation**: Automatic support for new pairs

### Architecture Scalability
- **Microservices**: Service can be split into auth and rate services
- **Message Queues**: Async processing for high-volume rate updates
- **Load Balancing**: Multiple instances with shared database
- **Caching Layer**: Redis for distributed caching across instances

##  Testing

### Default Test Users
- **Admin User**: username: `admin`, password: `admin123`
- **Regular User**: username: `testuser`, password: `user123`

### Running Tests

The application includes comprehensive unit and integration tests:

**Test Coverage:**
- Unit Tests: Service layer, security components, exception handlers
- Integration Tests: REST endpoints with authentication  
- Repository Tests: JPA repository functionality with test database

**Run all tests:**
```bash
./mvnw test
```

**Run specific test categories:**
```bash
# Unit tests only
./mvnw test -Dtest="*Test"

# Integration tests only  
./mvnw test -Dtest="*IntegrationTest"

# Repository tests only
./mvnw test -Dtest="*RepositoryTest"
```

**Test Configuration:**
- Uses H2 in-memory database for testing
- MockWebServer for external API testing
- Separate test application configuration
- Test data factory for consistent test objects

### Manual Testing
Use the provided Postman collection or curl commands to test all endpoints.

##  Docker Configuration

**Dockerfile:**
```dockerfile
FROM openjdk:17-jdk-slim
COPY target/forex-rate-aggregator-1.0.0.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java","-jar","/app.jar"]
```

**Docker Compose:**
```yaml
version: '3.8'
services:
  app:
    build: .
    ports:
      - "8080:8080"
    environment:
      - SPRING_PROFILES_ACTIVE=prod
      - DATABASE_URL=jdbc:postgresql://db:5432/forexdb
  db:
    image: postgres:13
    environment:
      POSTGRES_DB: forexdb
      POSTGRES_USER: forex_user
      POSTGRES_PASSWORD: secure_password
```

##  Contributing

1. Fork the repository
2. Create a feature branch
3. Make your changes
4. Add tests for new functionality
5. Submit a pull request

##  Support

For questions or issues:
- Create an issue in the repository
- Email: support@wiremit.com
- Documentation: See inline code comments

##  License

This project is licensed under the MIT License - see the LICENSE file for details.

---

**Built with ❤️ for Wiremit Technical Assessment**
