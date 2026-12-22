# Redis Rate Limiter

A distributed rate-limiting implementation built with **Java, Spring Boot, Redis, and Lua scripting**.

This project explores and implements four popular rate-limiting algorithms using Redis as a centralized state store. The goal is to understand how different algorithms control request traffic, handle concurrency, and maintain performance in distributed systems.

## 🚀 Implemented Algorithms

| Algorithm | Redis Data Structure | Time Complexity | Key Characteristics |
|---|---|---|---|
| Fixed Window | String (Counter) | O(1) | Counts requests within fixed time intervals |
| Sliding Window Log | Sorted Set (ZSET) | O(log N + M) | Tracks individual request timestamps |
| Leaky Bucket | Hash | O(1) | Controls incoming traffic using lazy leaking |
| Token Bucket | Hash | O(1) | Allows controlled bursts using token replenishment |

## 🏗️ Architecture

The application uses a layered structure:

1. **RateLimitFilter:** Intercepts incoming HTTP requests and applies rate-limiting rules.
2. **RateLimiter:** Defines a common interface for different rate-limiting algorithms.
3. **Rate Limiter Implementations:** Each algorithm implements its own request validation strategy.
4. **Redis:** Maintains distributed rate-limiting state.
5. **Lua Scripts:** Execute Redis operations atomically to prevent race conditions.

## 📂 Project Structure

```text
src/
├── main/
│   ├── java/
│   │   └── com/ratelimiting/ratelimiter/
│   │       ├── config/
│   │       │   └── RedisScriptConfig.java
│   │       │
│   │       ├── controller/
│   │       │   └── TestController.java
│   │       │
│   │       ├── filter/
│   │       │   └── RateLimitFilter.java
│   │       │
│   │       ├── limiter/
│   │       │   ├── FixedWindowRateLimiter.java
│   │       │   ├── SlidingWindowRateLimiter.java
│   │       │   ├── LeakyBucketRateLimiter.java
│   │       │   ├── TokenBucketRateLimiter.java
│   │       │   └── RateLimiter.java
│   │       │
│   │       ├── model/
│   │       │   └── RateLimitResult.java
│   │       │
│   │       └── RatelimiterApplication.java
│   │
│   └── resources/
│       └── scripts/
│           ├── fixed_window.lua
│           ├── sliding_window.lua
│           ├── leaky_bucket.lua
│           └── token_bucket.lua
```

## ⚙️ Technology Stack

- **Java** – Core implementation.
- **Spring Boot** – Application framework.
- **Spring Data Redis** – Redis integration.
- **Redis** – Centralized storage for rate-limiting state.
- **Lua** – Atomic execution of rate-limiting operations.
- **Docker** – Running Redis locally.

## 🧠 How Each Algorithm Works

### 1. Fixed Window Counter

Divides time into fixed intervals and maintains a request counter for each interval.

**How it works:**
- Increment the Redis counter for every incoming request.
- Set an expiration time when the counter is created.
- Allow requests while the counter is within the configured limit.
- Reject requests exceeding the limit.

**Redis operation:** `INCR`, `EXPIRE`

**Limitation:** Can allow traffic bursts around window boundaries.

### 2. Sliding Window Log

Maintains individual request timestamps inside a Redis Sorted Set.

**How it works:**
- Store each request timestamp as a sorted-set score.
- Remove timestamps outside the current rolling window.
- Count the remaining requests.
- Allow or reject the incoming request based on the configured limit.

**Redis operations:** `ZADD`, `ZREMRANGEBYSCORE`, `ZCARD`

**Advantage:** Provides precise rolling-window request tracking.

**Limitation:** Requires O(N) storage for N tracked requests.

### 3. Meter-Based Leaky Bucket

Models incoming requests as water entering a bucket that continuously leaks at a configured rate.

**How it works:**
- Maintain the current water level and last leakage timestamp.
- Calculate elapsed time whenever a request arrives.
- Calculate the amount of water that would have leaked.
- Update the water level.
- Reject requests if adding another request exceeds bucket capacity.

**Redis operations:** `HGET`, `HSET`, `PEXPIRE`

**Advantage:** O(1) state per user without background cleanup or leaking schedulers.

### 4. Token Bucket

Maintains a bucket of available tokens that replenish over time.

**How it works:**
- Maintain available tokens and the last refill timestamp.
- Calculate regenerated tokens based on elapsed time.
- Enforce the maximum bucket capacity.
- Consume one token for each accepted request.
- Reject requests when no tokens are available.

**Redis operations:** `HGET`, `HSET`, `PEXPIRE`

**Advantage:** Supports controlled traffic bursts while maintaining an average request rate.

## ⚡ Why Redis Lua Scripts?

Rate limiting is a concurrent operation.

Imagine two application instances receiving requests for the same user simultaneously.

Without atomic execution, both instances could read the same counter or bucket state and independently approve requests, exceeding the configured limit.

Redis Lua scripts solve this by executing the complete rate-limiting operation atomically.

This ensures that reading state, calculating limits, validating requests, and updating Redis happen as one indivisible operation relative to other Redis commands.

The project uses Spring Data Redis script configuration to execute Lua scripts.

## 🐳 Running Redis with Docker

Make sure Docker Desktop is running.

Start a Redis container:

```bash
docker run -d \
  --name redis-rate-limiter \
  -p 6379:6379 \
  redis:7-alpine
```

If the container already exists, start it using:

```bash
docker start redis-rate-limiter
```

Verify Redis:

```bash
docker exec -it redis-rate-limiter redis-cli ping
```

Expected output:

```text
PONG
```

## ▶️ Running the Application

**Prerequisites:**
- Java 21 or compatible JDK.
- Maven.
- Docker.
- Redis running on port `6379`.

Clone the repository:

```bash
git clone <YOUR_REPOSITORY_URL>
cd <YOUR_PROJECT_DIRECTORY>
```

Build the project:

```bash
./mvnw clean install
```

On Windows PowerShell:

```powershell
.\mvnw.cmd clean install
```

Run the Spring Boot application:

```bash
./mvnw spring-boot:run
```

On Windows:

```powershell
.\mvnw.cmd spring-boot:run
```

## 📊 Key Engineering Concepts Explored

- Distributed rate limiting.
- Redis data structures and expiration.
- Atomic operations using Lua scripting.
- Concurrency control across application instances.
- Lazy time-based calculations.
- Sliding time windows.
- Request throttling and HTTP 429 responses.
- Trade-offs between memory consumption, accuracy, and performance.

## 🎯 Project Goals

The primary objective is to understand how rate limiters work internally and how different algorithms solve the same traffic-control problem using different data structures and strategies.

This implementation also provides a foundation for evolving the project into a reusable Spring Boot Rate Limiter library or starter.

## 📌 Future Improvements

- Configurable rate-limiting strategies through application properties.
- Per-user and per-IP rate-limiting policies.
- Custom rate-limit key resolution.
- Integration with Spring Security.
- Standardized rate-limit response headers.
- Convert the implementation into a reusable Spring Boot Starter.
- Add unit, integration, and concurrent-load tests.
- Benchmark the algorithms under different traffic patterns.

## 👨‍💻 Author

**Dipankar Sethi**

Exploring backend engineering, distributed systems, Redis, and scalable system design.

---

⭐ If you find this project useful, consider giving it a star!
