# Caching Proxy

<p align="center">
  <img src="https://cdn.jsdelivr.net/gh/devicons/devicon@latest/icons/java/java-original-wordmark.svg" width="120" />
  <br/>
  <strong>Java for servers</strong>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Backend-12733A?style=flat" />
  <img src="https://img.shields.io/badge/Networking-2563EB?style=flat" />
  <img src="https://img.shields.io/badge/Servers-6A5ACD?style=flat" />
</p>

A Java-based caching proxy server that forwards HTTP requests to an origin server, stores eligible responses in memory, and reuses cached responses to reduce unnecessary network requests.

This project is part of the [roadmap.sh Caching Server project](https://roadmap.sh/projects/caching-server).

## Features

- HTTP reverse proxy with configurable origin server and listening port.
- In-memory response caching with configurable TTL.
- Cache hit/miss identification through the `X-Cache` response header.
- LRU (Least Recently Used) eviction strategy.
- Configurable maximum cache capacity.
- HTTP cache directives: `no-store`, `private`, and `no-cache`.
- Conditional request revalidation using ETag and Last-Modified.
- HTTP `Vary` header support for request-specific cache variants.
- GET-only response caching; other methods are forwarded without caching.
- Request and response header forwarding with hop-by-hop header filtering.
- Cache statistics: hits, misses, and evictions.
- Cache management through CLI commands and HTTP endpoints.
- Basic request validation and HTTP error handling.
- Concurrent cache access protection.

## Tech Stack

| Technology | Purpose |
|---|---|
| Java 21 | Application development |
| Maven | Dependency and build management |
| Java HTTP Client | Forwarding requests to origin servers |
| Java HTTP Server | Handling incoming proxy and management requests |
| ConcurrentHashMap | In-memory cache storage |
| LinkedHashMap | LRU access-order tracking |
| AtomicLong | Thread-safe cache statistics |

## Architecture

The application separates responsibilities into dedicated components:

![Caching proxy architecture](docs/Architecture.png)

## Concepts & Technical Knowledge

This project explores concepts in HTTP communication, networking, reverse proxy architecture, caching, and backend development through practical implementation.

### 1. HTTP Fundamentals

- **HTTP Requests:** Messages sent by clients to servers to request resources or perform operations.
- **HTTP Responses:** Messages returned by servers containing a status code, headers, and an optional body.
- **HTTP Methods:** Define the intended operation of a request, such as `GET`, `POST`, `PUT`, `PATCH`, and `DELETE`.
- **HTTP Headers:** Metadata that provides additional information about requests and responses.
- **HTTP Status Codes:** Indicate the outcome of an HTTP request, such as `200 OK`, `304 Not Modified`, `404 Not Found`, and `500 Internal Server Error`.
- **Request Bodies:** Data sent by clients to servers, commonly used with methods such as `POST` and `PUT`.
- **Response Bodies:** Data returned by servers, such as JSON, HTML, or other resources.

### 2. Proxy Servers & Networking

- **Proxy Server:** An intermediary that receives client requests and communicates with other servers on their behalf.
- **Reverse Proxy:** A proxy that sits in front of an origin server and forwards incoming client requests to it.
- **Origin Server:** The server responsible for providing the requested resource.
- **HTTP Forwarding:** Receiving an HTTP request and forwarding an equivalent request to the origin server.
- **Request Header Forwarding:** Preserving relevant client headers when forwarding requests to the origin server.
- **Response Header Forwarding:** Passing relevant origin response headers back to the client.
- **Hop-by-Hop Headers:** HTTP headers that apply only to a single connection and must not be forwarded unchanged by proxies.
- **URL Parsing:** Breaking down URLs into components such as protocol, host, path, and query parameters.
- **HTTP Client:** A component responsible for sending HTTP requests to external servers.
- **HTTP Server:** A server that listens for incoming HTTP requests and sends responses.

### 3. Caching Fundamentals

- **Caching:** Temporarily storing previously retrieved data to avoid repeatedly requesting the same resources.
- **Cache Lookup:** Searching the cache for a previously stored response matching an incoming request.
- **Cache Hit:** Occurs when the requested response is found in the cache and can be reused.
- **Cache Miss:** Occurs when the requested response is not found in the cache, requiring a request to the origin server.
- **Cache Key:** A unique identifier used to associate a request with its cached response.
- **In-Memory Caching:** Storing cached data in RAM for fast access.
- **TTL (Time To Live):** Defines how long a cached entry remains valid.
- **Cache Expiration:** Removing cached entries when their configured lifetime has elapsed.
- **Cache Invalidation:** Removing cached entries when they are no longer usable.
- **Cache Clearing:** Removing stored cache entries manually or programmatically.
- **Cache-Control:** HTTP directives that define how responses can be stored and reused, such as `max-age`, `no-store`, `private`, and `no-cache`.
- **Cacheability:** Determining whether an HTTP response is suitable for storage based on its status code and caching directives.

### 4. HTTP Caching & Revalidation

- **Conditional Requests:** HTTP requests containing validators such as `If-None-Match` or `If-Modified-Since` to check whether a resource has changed.
- **Cache Revalidation:** Checking a cached response with the origin server to determine whether the stored representation is still valid.
- **ETag:** An HTTP response header containing an entity tag used to identify a particular version of a resource.
- **Last-Modified:** An HTTP response header indicating when a resource was last modified.
- **If-None-Match:** A conditional request header used to compare an ETag with the current resource version.
- **If-Modified-Since:** A conditional request header used to check whether a resource has changed since a specified date.
- **304 Not Modified:** An HTTP status code indicating that the cached representation can still be reused without downloading the resource again.
- **Cache Reuse:** Serving a previously stored response body when the origin server confirms that the resource has not changed.

### 5. Backend & Application Architecture

- **CLI (Command-Line Interface):** An interface that allows users to interact with an application through terminal commands and arguments.
- **Application Configuration:** Centralizing settings such as the listening port, origin server address, and maximum cache capacity.
- **Concurrency:** The ability of an application to handle multiple operations during overlapping periods.
- **Thread Safety:** Ensuring that shared resources can be accessed concurrently without causing inconsistent data or race conditions.
- **ConcurrentHashMap:** A thread-safe Java map implementation used for shared in-memory storage.
- **Separation of Responsibilities:** Organizing application components so that each class handles a specific responsibility.
- **Connection Timeout:** The maximum time allowed to establish a connection with the origin server.
- **Request Timeout:** The maximum time allowed for an origin server request to complete.

### 6. Performance & Observability

- **Cache Efficiency:** Reducing unnecessary network requests, response latency, and origin server workload through caching.
- **Custom HTTP Headers:** Adding metadata to responses, such as `X-Cache: HIT` or `X-Cache: MISS`, to indicate whether the response came from the cache or origin server.
- **Cache Statistics:** Tracking hits, misses, and evictions to observe cache behavior.
- **Request Monitoring:** Observing incoming requests and their processing behavior during development and testing.

### 7. Cache Eviction & Capacity Management

- **Cache Capacity:** The maximum number of entries the cache can store.
- **LRU (Least Recently Used):** An eviction strategy that removes the entry that has gone unused for the longest time.
- **Cache Eviction:** Automatically removing entries when the cache exceeds its configured capacity.
- **Access Order:** Tracking the order in which cached entries are accessed to support LRU eviction.
- **Resource Management:** Controlling memory usage by limiting the number of cached entries.

## Installation & Usage

### Linux

#### Requirements

- Linux x86-64
- Java 21 or later
- Maven
- Network access to the configured origin server

#### Build

Clone the repository and build the application:

```bash
git clone https://github.com/Abdev314/devops-labs.git
cd devops-labs/Caching-proxy
mvn clean package
```

#### Run

There are two ways to run the proxy.

**Option 1 : Add the launcher to your PATH**

Copy the `caching-proxy` launcher to a directory in your `PATH`, such as `~/.local/bin`:

```bash
cp caching-proxy ~/.local/bin/
chmod +x ~/.local/bin/caching-proxy
```

You can then start the proxy from anywhere:

```bash
caching-proxy
```

**Option 2 : Run the JAR directly**

From inside the `Caching-proxy` project directory:

```bash
java -jar target/Caching-proxy-1.0-SNAPSHOT.jar
```

Both methods start the same Caching Proxy application.

#### Configuration

Command-line options can be passed when starting the proxy.

Using the launcher:

```bash
caching-proxy --port 8080 --origin https://dummyjson.com
```

Using the JAR:

```bash
java -jar target/Caching-proxy-1.0-SNAPSHOT.jar \
  --port 8080 \
  --origin https://dummyjson.com
```

For example, to limit the cache to 200 entries:

```bash
caching-proxy \
  --port 8080 \
  --origin https://dummyjson.com \
  --max-entries 200
```

---

### Windows

#### Requirements

- Windows 10 or later
- 64-bit x86 processor
- Network access to the configured origin server

#### Installation

Download the latest Windows installer from the project's GitHub Releases.

Double-click the downloaded installer:

```text
CachingProxy-1.0.0.exe
```

The installer includes the required Java runtime, so a separate Java installation is not required.

After installation, launch **CachingProxy** from the Start Menu or desktop shortcut.

#### Configuration

The Windows application supports the same command-line options:

```text
CachingProxy.exe --port 8080 --origin https://dummyjson.com
```

For example:

```text
CachingProxy.exe --port 8080 --origin https://dummyjson.com --max-entries 200
```

---

### Make Requests

Once the proxy is running, send requests through port `8080`:

```bash
curl -i http://localhost:8080/products/1
```

The first request is forwarded to the origin server:

```http
X-Cache: MISS
```

Send the same request again:

```bash
curl -i http://localhost:8080/products/1
```

The response can then be served from the cache:

```http
X-Cache: HIT
```

The proxy also logs request and cache activity in the server console.


## CLI Commands

| Command | Description |
|---|---|
| `--port <number>` | Set the proxy listening port |
| `--origin <url>` | Set the origin server URL |
| `--max-entries <number>` | Configure maximum cache entries |
| `--cache-stats` | Display cache statistics |
| `--clear-cache` | Clear all cached entries |

Example:

```bash
mvn exec:java -Dexec.args="--port 8080 --origin https://dummyjson.com --max-entries 200"
```

Cache management commands must be executed while the proxy application is running.

```bash
mvn exec:java -Dexec.args="--cache-stats"
mvn exec:java -Dexec.args="--clear-cache"
```

## Cache Management API

The management server runs on port `8081`.

| Method | Endpoint | Description |
|---|---|---|
| `GET` | `/cache/stats` | Retrieve cache statistics |
| `POST` | `/cache/clear` | Clear all cached entries |
| `POST` | `/cache/reset-stats` | Reset cache statistics |

Example:

```bash
curl http://localhost:8081/cache/stats
```

Example response:

```json
{
  "hits": 10,
  "misses": 4,
  "evictions": 2
}
```

Clear the cache:

```bash
curl -X POST http://localhost:8081/cache/clear
```

Reset statistics:

```bash
curl -X POST http://localhost:8081/cache/reset-stats
```

## Error Handling

The proxy handles common request and origin server failures:

| Status | Meaning |
|---|---|
| `400 Bad Request` | Invalid request detected by the proxy |
| `502 Bad Gateway` | Failed communication with the origin server |
| `503 Service Unavailable` | Interrupted origin request |
| `504 Gateway Timeout` | Origin server request timed out |

Origin response status codes, including `404 Not Found`, are forwarded to the client rather than automatically converted into proxy errors.

## Testing

JUnit 5 is configured for unit testing.

Run the test suite:

```bash
mvn test
```

The current tests cover basic cache storage, retrieval, missing entries, statistics, removal, and clearing. Additional coverage for TTL, LRU eviction, HTTP behavior, and concurrency remains future work.

## Limitations & Future Improvements

- Cache storage is in-memory and does not persist across application restarts.
- The management server uses a fixed port (`8081`).
- Cache capacity is configured by entry count rather than memory consumption.
- The implementation provides basic request validation, not complete HTTP protocol validation.
- Automated integration testing and broader unit test coverage remain future improvements.

## Project Goal

The goal of this project is to understand how HTTP proxies and caching systems work internally by building one from the ground up.

It provides practical experience with Java networking, HTTP communication, backend architecture, concurrency, cache management, and server-side application development.

