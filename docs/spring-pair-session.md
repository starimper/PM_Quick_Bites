# Spring Java Pair Session (TSIS 4 / TSIS 5 action)

Participants: Bekzhan Arman, Baidayev Ruslan
Date: [WRITE THE REAL DATE]
Duration: [WRITE THE REAL TIME, planned 3 hours]
Goal: Close the Spring Java gap (Advanced needed, we were Intermediate), practicing Spring Security, JPA and error handling on the login and order features.

## What we covered
Fill in only what you really did. Examples to adapt:

### 1. Spring Security
- How the security filter chain works (`SecurityConfig`)
- Why we use stateless JWT instead of sessions
- Role checks with `hasRole` and `hasAnyRole`
- Password hashing with BCrypt
- [YOUR NOTES]

### 2. JPA
- Entity mapping (`AppUser`, `@Entity`, `@Table`, `@Column`)
- Repository methods such as `findByEmailIgnoreCase`
- `@Transactional` and when to use `readOnly = true`
- Why `ddl-auto: validate` with Flyway migrations
- [YOUR NOTES]

### 3. Error handling
- `ApiException` plus `@RestControllerAdvice`
- Consistent error responses (ProblemDetail)
- Validation errors from `@Valid` and `MethodArgumentNotValidException`
- [YOUR NOTES]

## What we learned
- [YOUR POINT 1]
- [YOUR POINT 2]

## Open questions / next steps
- [e.g. add integration tests for the security rules]
- [e.g. review each other's pull requests]

## Result
- Code reviewed: [files]
- Changes made after the session: [PR links]
