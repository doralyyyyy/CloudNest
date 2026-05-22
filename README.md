# CloudDrive

Distributed net disk backend built with Java 17, Spring Boot, MySQL, Redis and MinIO.

## Features

- User registration and login
- JWT authentication
- Folder management
- File listing, rename, move, delete to recycle bin
- Simple upload and instant upload check
- Chunk upload scaffold
- Recycle bin
- Share scaffold
- Admin scaffold

## Tech Stack

- Spring Boot 3.5.x
- MyBatis-Plus
- MySQL 8
- Redis 7
- MinIO
- Spring Security
- Swagger / OpenAPI

## Run

```bash
./mvnw spring-boot:run
```

## Docker

```bash
docker compose up -d
```

## Swagger

- http://localhost:8080/swagger-ui/index.html

## MinIO Console

- http://localhost:9001

## Default Accounts

- admin / admin123456
- test / test123456
