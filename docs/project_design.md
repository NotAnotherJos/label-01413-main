# Word文件翻译系统 - 项目设计文档

## 1. 系统架构

```mermaid
flowchart TD
    subgraph Client["客户端"]
        A[Web界面/VBA客户端]
    end
    
    subgraph Backend["后端服务 :8080"]
        B[Controller层]
        C[Service层]
        D[Mapper层]
        E[异步任务处理]
    end
    
    subgraph External["外部服务"]
        F[Deepseek API]
    end
    
    subgraph Storage["存储层"]
        G[(MySQL数据库)]
        H[文件存储]
    end
    
    A -->|HTTP/REST| B
    B --> C
    C --> D
    C --> E
    E -->|翻译请求| F
    D --> G
    C --> H
    
    style Backend fill:#e1f5fe
    style Storage fill:#fff3e0
    style External fill:#f3e5f5
```

## 2. ER图

```mermaid
erDiagram
    USER ||--o{ TRANSLATION_TASK : creates
    USER ||--o{ GLOSSARY : manages
    TRANSLATION_TASK ||--o{ TRANSLATION_HISTORY : generates
    TRANSLATION_TASK ||--o{ GENERATED_GLOSSARY : produces
    
    USER {
        bigint id PK
        varchar username
        varchar password
        varchar api_key
        datetime created_at
        datetime updated_at
    }
    
    GLOSSARY {
        bigint id PK
        bigint user_id FK
        varchar chinese_term
        varchar english_term
        varchar category
        datetime created_at
    }
    
    TRANSLATION_TASK {
        bigint id PK
        bigint user_id FK
        varchar task_no
        varchar original_filename
        varchar original_file_path
        varchar translated_file_path
        varchar glossary_file_path
        int status
        int total_paragraphs
        int translated_paragraphs
        int api_translated_count
        int glossary_matched_count
        datetime estimated_completion
        datetime started_at
        datetime completed_at
        datetime created_at
    }
    
    TRANSLATION_HISTORY {
        bigint id PK
        bigint task_id FK
        bigint user_id FK
        varchar original_text
        varchar translated_text
        int translation_source
        datetime created_at
    }
    
    GENERATED_GLOSSARY {
        bigint id PK
        bigint task_id FK
        varchar chinese_term
        varchar english_term
        int source_type
        datetime created_at
    }
```

## 3. 核心模块说明

### 3.1 用户管理模块
- 用户注册/登录（JWT认证）
- API密钥管理
- 个人信息维护

### 3.2 术语库管理模块
- Excel批量导入（支持百万级数据）
- 术语CRUD操作
- 分类管理
- 精准匹配查询（使用数据库索引优化）

### 3.3 翻译任务模块
- Word文件上传
- 异步翻译处理
- 进度实时更新
- 翻译时间预估

### 3.4 翻译核心逻辑
- 优先级：术语库精准匹配 > Deepseek API翻译
- API翻译内容标记（橙色高亮）
- 保持原文档排版格式
- 字体设置：Times New Roman

### 3.5 文件管理模块
- 原文件存储
- 译文下载
- 术语文件生成与下载
- 历史记录查询

## 4. 接口清单

### 4.1 用户模块 (UserController)
| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/user/register | 用户注册 |
| POST | /api/user/login | 用户登录 |
| PUT | /api/user/api-key | 更新API密钥 |
| GET | /api/user/info | 获取用户信息 |

### 4.2 术语库模块 (GlossaryController)
| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/glossary/import | 导入术语Excel |
| GET | /api/glossary/list | 分页查询术语 |
| POST | /api/glossary | 新增术语 |
| PUT | /api/glossary/{id} | 更新术语 |
| DELETE | /api/glossary/{id} | 删除术语 |
| GET | /api/glossary/export | 导出术语Excel |

### 4.3 翻译任务模块 (TranslationController)
| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/translation/upload | 上传待翻译Word文件 |
| POST | /api/translation/{taskId}/start | 开始翻译任务 |
| GET | /api/translation/{taskId}/progress | 获取翻译进度 |
| GET | /api/translation/{taskId}/download | 下载翻译后的文件 |
| GET | /api/translation/{taskId}/glossary | 下载生成的术语文件 |
| GET | /api/translation/history | 获取翻译历史记录 |
| GET | /api/translation/list | 获取任务列表 |

## 5. 技术选型

| 组件 | 技术 | 版本 |
|------|------|------|
| 运行时 | Java | 17 |
| 框架 | Spring Boot | 3.2.x |
| ORM | MyBatis-Plus | 3.5.x |
| 数据库 | MySQL | 8.0 |
| 文档处理 | Apache POI | 5.2.x |
| API文档 | Knife4j | 4.3.x |
| 认证 | JWT | - |
| 异步处理 | Spring Async | - |

## 6. 关键设计决策

### 6.1 术语库百万级数据处理
- 使用MySQL索引优化查询（chinese_term字段建立索引）
- 批量导入使用分批次处理（每批1000条）
- 翻译时使用内存缓存热点术语

### 6.2 翻译进度与时间预估
- 基于已翻译段落数/总段落数计算进度
- 时间预估 = 平均单段翻译时间 × 剩余段落数

### 6.3 Word格式保持
- 使用Apache POI的XWPFDocument处理docx
- 逐段落处理，保留Run级别的样式
- 仅修改文本内容，不改变格式属性
