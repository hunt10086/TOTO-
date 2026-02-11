# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## Project Overview

This is a Spring Boot-based smart gallery backend application that provides image management services with user authentication, space management, and image processing capabilities. The application uses MySQL for data storage, Redis for caching and session management, and Tencent COS for object storage.

## Key Technologies

- **Framework**: Spring Boot 3.5.4 with Java 17
- **Database**: MySQL with MyBatis-Plus for ORM
- **Cache**: Redis with Spring Session for distributed sessions
- **File Storage**: Tencent COS (Cloud Object Storage)
- **Documentation**: Knife4j/OpenAPI 3 for API documentation
- **Utilities**: Hutool, Lombok, Gson
- **Distributed Lock**: Redisson

## Build and Development Commands

### Running the Application
```bash
# Development mode with local profile
mvn spring-boot:run -Dspring-boot.run.profiles=local

# Production mode
mvn spring-boot:run

# Build the application
mvn clean package

# Run tests
mvn test

# Run with Maven wrapper
./mvnw spring-boot:run
```

### Testing
```bash
# Run all tests
mvn test

# Run specific test class
mvn test -Dtest=SmartGalleryBackendApplicationTests

# Run with coverage
mvn clean test jacoco:report
```

## Architecture Overview

### Core Domain Entities
- **User**: User management with roles (USER, ADMIN)
- **Picture**: Image management with review status, metadata, and COS storage
- **Space**: User spaces with level-based limits and usage tracking

### Key Services
- **PictureService**: Handles image upload, processing, compression, and management
- **SpaceService**: Manages user spaces with distributed locks and transactional operations
- **UserService**: User authentication and management

### Controllers
- **PictureController**: Image upload, search, review, and management endpoints
- **SpaceController**: Space creation, management, and level configuration
- **UserController**: Authentication and user management
- **FileController**: File upload handling

### Configuration Files
- `application.yml`: Main configuration with database, Redis, and server settings
- `application-local.yml`: Local development profile with COS credentials and file upload limits

## Important Patterns and Conventions

### Authentication and Authorization
- Uses custom `@AuthCheck` annotation for role-based access control
- Session management with Redis for distributed sessions
- User roles defined in `UserRoleEnum` (USER, ADMIN)

### Transaction Management
- Programmatic transactions using `TransactionTemplate` for multi-table operations
- Distributed locks with Redisson to prevent race conditions

### File Upload Patterns
- Template pattern for different upload strategies (file vs URL)
- Image processing with compression and scaling after COS upload
- Asynchronous deletion of COS resources

### Error Handling
- Centralized exception handling with `GlobalExceptionHandler`
- Custom exceptions with `ErrorCode` enum
- Consistent response format with `BaseResponse`

### Caching Strategy
- Redis caching for homepage data to reduce database pressure
- Cache keys following pattern `REDIS_PICTURE:*` and `REDIS_PICTURE_LIST:*`

## Database Schema

### Key Tables
- `user`: User accounts with authentication
- `picture`: Image metadata with review status and COS references
- `space`: User spaces with level and usage tracking

### MyBatis-Plus Configuration
- Global logical deletion with `isDelete` field
- Automatic pagination support
- XML mappers in `src/main/resources/com/day/mapper/`

## API Documentation

- Swagger UI available at `/api/swagger-ui.html`
- Knife4j enhanced documentation with Chinese language support
- API groups organized by controller packages

## Environment-Specific Configuration

### Local Development
- Uses `application-local.yml` for development settings
- COS credentials configured for Tencent Cloud
- File upload limit: 10MB
- Extended session timeout (864000 seconds)

### Production
- Uses `application.yml` for base configuration
- Standard session timeout (3600 seconds)
- Database: MySQL on localhost:3306/smartGallery

## Key Business Logic

### Image Processing Pipeline
1. Upload to COS
2. Image compression and scaling
3. Generate multiple image URLs (original, compressed, scaled)
4. Cache metadata in Redis
5. Store in database with review status

### Space Management
- Level-based space limits (count and size)
- Distributed locks during space creation
- Transactional operations for space updates
- Usage tracking against limits

### Review System
- Images require admin approval before public access
- Review status tracking with `PictureReviewStatusEnum`
- Batch operations for admin users