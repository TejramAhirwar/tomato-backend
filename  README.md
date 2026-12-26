# Tomato Backend
Order API, async dispatch worker (queue, scheduled worker, never in HTTP request), rider location ingestion, SSE live tracking at GET /api/orders/{id}/track, OpenAPI at /docs.
Double assignment prevention: synchronized accept + JPA @Version optimistic locking + check riderId is null + capacity count in transaction.
Late accept: offer expires in 30s, accept after expiry returns OFFER_EXPIRED.
Location scale: latest rider location only, intended Redis GEO in production, DB stores latest ping, riders silent 60s go offline. Nearest rider by Haversine radius search.
Payment webhook HMAC-SHA256 verified, replay rejected by unique event id.
AI support answers from real order data via tool lookup, never invents status, classifies delay reason.
Env: DATABASE_URL, DB_USER, DB_PASS, EVAL_ENABLED=true, WEBHOOK_SECRET=whsec_aiopen_r2_test
