# 个人博客 API 文档

Base URL: `http://localhost:8080`

## 认证

### 登录
```
POST /api/auth/login
```
Request:
```json
{ "username": "admin", "password": "123456" }
```
Response:
```json
{ "code": 200, "message": "success", "data": { "token": "xxx", "user": { "id": 1, "username": "admin", "nickname": "管理员", "avatar": null, "role": "admin" } } }
```

## 文章 (公开)

### 获取文章列表
```
GET /api/articles?page=1&size=10&categoryId=&tagId=
```

### 获取文章详情
```
GET /api/articles/{id}
```

## 分类 (公开)

### 获取分类列表
```
GET /api/categories
```

### 获取分类详情
```
GET /api/categories/{id}
```

## 标签 (公开)

### 获取标签列表
```
GET /api/tags
```

### 获取标签详情
```
GET /api/tags/{id}
```

## 搜索

### 搜索文章
```
GET /api/search?keyword=xxx&page=1&size=10
```

### 搜索建议
```
GET /api/search/suggest?keyword=xxx
```

---

## 管理后台 (需要 JWT 认证)

Headers: `Authorization: Bearer {token}`

### 文章管理
```
GET    /api/admin/articles         文章列表
GET    /api/admin/articles/{id}    文章详情
POST   /api/admin/articles         创建文章
PUT    /api/admin/articles/{id}    更新文章
DELETE /api/admin/articles/{id}    删除文章
```

### 创建/更新文章 Request:
```json
{
  "title": "标题",
  "summary": "摘要",
  "coverImage": "封面图URL",
  "categoryId": 1,
  "status": "draft | published | private",
  "isPublic": true,
  "contentMd": "# Markdown 内容",
  "tagIds": [1, 2]
}
```

### 分类管理
```
POST   /api/admin/categories       创建分类
PUT    /api/admin/categories/{id}  更新分类
DELETE /api/admin/categories/{id}  删除分类
```

### 标签管理
```
POST   /api/admin/tags       创建标签
PUT    /api/admin/tags/{id}  更新标签
DELETE /api/admin/tags/{id}  删除标签
```

---

## 统一响应格式

```json
{
  "code": 200,
  "message": "success",
  "data": {}
}
```

错误响应：
```json
{
  "code": 400,
  "message": "参数错误",
  "data": null
}
```
