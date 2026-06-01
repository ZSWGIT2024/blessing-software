---
name: API conventions
description: API patterns and conventions used in this project
type: reference
---

# API Conventions

- All responses use `Result<T>`: `{ code: 0, msg: "操作成功", data: T }`
- Code 0 = success, 1 = failure
- Paginated responses use `PageBean<T>` with PageHelper
- Auth-excluded endpoints: `/user/register`, `/user/login`, `/user/loginByCode`, `/user/captcha`, `/user/sendSMSCode`, `/user/refreshToken`
- File upload: `FileUploadController` for regular files, `ChunkUploadController` for large files
- File size limits configured in `application.yml` (multipart)
- VIP pricing in `application.yml` under `vip` config section
