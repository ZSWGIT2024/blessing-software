# API Design

## Response Envelope

All APIs use `Result<T>`: `{ code: 0, msg: "操作成功", data: T }`. Code 0 = success, 1 = failure.

## Auth-Excluded Endpoints

These bypass login interceptor: `/user/register`, `/user/login`, `/user/loginByCode`, `/user/captcha`, `/user/sendSMSCode`, `/user/refreshToken`.

## Pagination

Uses PageHelper (MyBatis plugin). Controller receives `pageNum`/`pageSize`, service layer starts PageHelper before query, returns `PageBean<T>`.

## Naming Convention

- RESTful resource URLs: `/resource`, `/resource/{id}`
- Controller methods: CRUD verbs (`list`, `getInfo`, `add`, `update`, `delete`)
- Return type: always `Result<T>`
- Paginated list: `Result<PageBean<T>>`

## Validation

- DTO fields use Jakarta Validation annotations (`@NotBlank`, `@Size`, `@Pattern`)
- Custom validation via `@State` annotation for enum-like fields
- Global exception handler normalizes validation errors into `Result.error()`

## Request Logging

`RequestLogFilter` logs all incoming requests (method, URI, IP, duration) for audit trail.

## File Upload

- `FileUploadController` handles single/multi-file upload
- `ChunkUploadController` handles chunked upload for large files
- OSS upload via `OssUploadService` (Aliyun), local storage also configurable
