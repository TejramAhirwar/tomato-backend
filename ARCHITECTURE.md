# Architecture

## Architecture Diagram

```mermaid
flowchart TD
    subgraph Users
        C[Customer]
        R[Restaurant]
        D[Rider]
    end

    API[Spring Boot API]

    DB[(Neon PostgreSQL)]

    C -->|Place Order / Track Order| API
    R -->|Accept / Prepare / Mark READY| API
    D -->|Accept / Reject Offer / Update Status| API

    API <-->|Read / Write Data| DB

    API -->|READY Order| Q[Dispatch Queue]

    Q --> W[Dispatch Worker<br/>Every 2 Seconds]

    W -->|Find Nearest Available Rider| D
    W -->|Create Delivery Offer| DB

    D -->|Accept / Reject Offer| API

    P[Payment Gateway<br/>Razorpay / Stripe]
    P -->|Payment Webhook| API
    API -->|Update Payment Status = PAID| DB

    API -->|SSE: /api/orders/{id}/track| C

    AI[AI Support Assistant]
    AI -->|Real Order Lookup| API
    API -->|Order Details / Status| DB
    AI -->|Delay Reason / Order Updates| C
```

## Data model
- app_users: id, role, lat, lng, online, capacity, last_ping_at
- orders: id, customer_id, restaurant_id, rider_id, status, total, paid, idempotency_key, pickup/drop lat-lng, version
- offers: id, order_id, rider_id, status, expires_at
- payment_events: id, order_id, created_at

## Key decisions and trade-offs
- Dispatch never runs in HTTP request. READY order goes to queue, scheduled worker creates nearest rider offer. Worker also scans DB for READY orders, so restart does not lose orders.
- Double assignment prevention: synchronized accept, check rider_id is null, JPA version optimistic locking, capacity check in transaction.
- Late accept: offer expires in 30 seconds, expired accept returns OFFER_EXPIRED, worker offers to next nearest rider.
- Location scale: only latest rider location stored, nearest by Haversine within 10 km. Production would use Redis GEO. Riders silent for 60 seconds go offline.
- Payment: HMAC-SHA256 signature, 5 minute timestamp check, unique event id rejects replay. ACCEPTED only after payment.
- Tracking: SSE instead of WebSocket, one-way push is enough. ETA from distance divided by 25 kmph.
- AI support: answer from real order data only, delay reason PAYMENT_PENDING, RESTAURANT_DELAY, NO_RIDER, or RIDER_DELAY.
- Auth: JWT per actor from eval endpoint, role inside token.
# AI support: answers only from real order lookup (tool-style), 
classifies delay as PAYMENT_PENDING / RESTAURANT_DELAY / NO_RIDER / RIDER_DELAY, never invents status.
# Auth: JWT per actor from eval endpoint, role in token.