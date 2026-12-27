# Tomato Backend

Food delivery backend: orders, async rider dispatch, live tracking, payment webhook, AI support.

Live: https://tomato-backend-e62h.onrender.com
Docs: https://tomato-backend-e62h.onrender.com/docs
Health: https://tomato-backend-e62h.onrender.com/actuator/health
Note: free tier sleeps after inactivity, first request may take 30-50s to wake.

## Setup
1. Copy .env.example values into environment variables.
2. Local: set DB_PASS, then run ./mvnw spring-boot:run (port 9090)
3. Docker: docker build -t tomato . && docker run -p 9090:9090 --env-file .env tomato
4. Deploy: Render Web Service, Docker runtime, set env vars from .env.example.

## Test logins
No fixed passwords. Create test actors:
POST /api/eval/actors {"riders":2,"restaurants":1,"customers":1,"near":{"lat":28.61,"lng":77.20},"rider_capacity":2}
Response gives id + JWT token for each customer, restaurant and rider. Use Authorization: Bearer <token>.

## Feature status
| Feature | Status |
|---|---|
| Eval actors + JWT | Done |
| Order create, idempotency-key | Done |
| Order status state machine | Done |
| Payment webhook HMAC + replay check | Done |
| Async dispatch queue + worker | Done |
| Rider offers, 30s expiry, capacity | Done |
| Rider location, 60s offline | Done |
| SSE live tracking + ETA | Done |
| AI support from real order data | Done |
| OpenAPI docs at /docs | Done |

## AI usage log
Used Meta AI as pair-programming assistant to plan architecture, generate boilerplate
controllers/services, debug Spring Boot startup, payment HMAC timestamp issue, and
Render deployment steps. All code was run, tested end-to-end on the deployed URL
(order PLACED -> payment -> ACCEPTED -> READY -> rider offer -> accept -> PICKED_UP -> DELIVERED)
and reviewed before commit.