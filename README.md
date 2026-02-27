# Word文件翻译系统

基于Spring Boot 3的Word文件翻译后端服务，支持Deepseek API翻译和自定义术语库。

## How to Run

### 环境要求
- Docker & Docker Compose
- JDK 17+（仅本地开发需要）
- Maven 3.8+（仅本地开发需要）

### Docker方式启动（推荐）

```bash
# 克隆项目
git clone <repository-url>
cd label-01413

# 启动所有服务
docker-compose up -d

# 查看日志
docker-compose logs -f backend
```

### 本地开发启动

```bash
# 1. 启动MySQL（可使用docker-compose只启动mysql）
docker-compose up -d mysql

# 2. 进入后端目录
cd backend

# 3. 编译运行
mvn spring-boot:run
```

### 访问地址
- API服务：http://localhost:8080
- API文档：http://localhost:8080/doc.html
- Swagger UI：http://localhost:8080/swagger-ui.html

## Services

| 服务 | 端口 | 说明 |
|------|------|------|
| backend | 8080 | Word翻译后端服务 |
| mysql | 3307 | MySQL 8.0数据库（映射到宿主机3307端口，容器内部仍为3306） |

### 核心功能模块

1. **用户管理**
   - 用户注册/登录（JWT认证）
   - API密钥管理

2. **术语库管理**
   - Excel批量导入（支持百万级数据）
   - 术语CRUD操作
   - 术语导出

3. **翻译任务**
   - Word文件上传
   - 异步翻译处理
   - 实时进度查询
   - 翻译时间预估

4. **翻译逻辑**
   - 术语库优先精准匹配
   - Deepseek API翻译（API翻译内容标记为橙色背景）
   - 保持原文档排版格式
   - 翻译后字体设置为 Times New Roman 6.0磅

5. **文件管理**
   - 翻译文件下载
   - 术语文件生成与下载
   - 历史记录查询

## 测试账号

| 用户名 | 密码 | 说明 |
|--------|------|------|
| admin | 123456 | 管理员账号 |
| test | 123456 | 测试账号 |

## 题目内容

我需要做一个word文件翻译的VBA系统，需要有以下功能：1.接入DeepseekAPI 2.支持自定义术语库，在没有填入API密钥的时候用术语库里的术语精准匹配翻译，接入API后术语库里有的优先精准匹配术语库里的翻译，如果译文内容是匹配API翻译的则标记为橙色，术语库为execl 文件，有两两列，中文列和对应的英文列，可能有几百万行3.翻译完毕自动生成一份中英对照的excel 术语文件4.有以下窗体按钮：API密钥填入，上传翻译文件，下载翻译文件，上传术语文件，下载本次翻译生成的术语文件，术语库管理，查看下载历史翻译记录5.显示翻译进度，预计翻译时间6.翻译好的文件字体为Times New Roman 6.0 7.翻译过程中不要破坏原文件排版格式

---

## 项目结构

```
label-01413/
├── README.md                 # 项目说明文档
├── docker-compose.yml        # Docker Compose配置
├── .gitignore               # Git忽略文件
├── docs/                    # 文档目录
│   └── project_design.md    # 项目设计文档
└── backend/                 # 后端项目代码
    ├── Dockerfile           # Docker构建文件
    ├── pom.xml              # Maven配置
    └── src/
        └── main/
            ├── java/com/translation/
            │   ├── TranslationApplication.java  # 启动类
            │   ├── common/                      # 公共模块
            │   │   ├── exception/              # 异常处理
            │   │   └── result/                 # 响应结果
            │   ├── config/                     # 配置类
            │   ├── controller/                 # 控制器层
            │   ├── dto/                        # 数据传输对象
            │   ├── entity/                     # 实体类
            │   ├── mapper/                     # 数据访问层
            │   ├── service/                    # 业务逻辑层
            │   ├── aspect/                     # AOP切面
            │   ├── interceptor/                # 拦截器
            │   └── util/                       # 工具类
            └── resources/
                ├── application.yml             # 应用配置
                └── db/
                    └── schema.sql              # 数据库脚本
```

## API接口文档

### 用户模块

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/user/register | 用户注册 |
| POST | /api/user/login | 用户登录 |
| PUT | /api/user/api-key | 更新API密钥 |
| GET | /api/user/info | 获取用户信息 |

### 术语库模块

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/glossary/import | 导入术语Excel |
| GET | /api/glossary/list | 分页查询术语 |
| POST | /api/glossary | 新增术语 |
| PUT | /api/glossary/{id} | 更新术语 |
| DELETE | /api/glossary/{id} | 删除术语 |
| GET | /api/glossary/export | 导出术语Excel |

### 翻译任务模块

| 方法 | 路径 | 描述 |
|------|------|------|
| POST | /api/translation/upload | 上传待翻译Word文件 |
| POST | /api/translation/{taskId}/start | 开始翻译任务 |
| GET | /api/translation/{taskId}/progress | 获取翻译进度 |
| GET | /api/translation/{taskId}/download | 下载翻译后的文件 |
| GET | /api/translation/{taskId}/glossary | 下载生成的术语文件 |
| GET | /api/translation/list | 获取任务列表 |
| GET | /api/translation/history | 获取翻译历史记录 |

## 技术栈

- **后端框架**: Spring Boot 3.2.5
- **ORM**: MyBatis-Plus 3.5.5
- **数据库**: MySQL 8.0
- **文档处理**: Apache POI 5.2.5
- **API文档**: Knife4j 4.3.0
- **认证**: JWT
- **工具库**: Hutool

## 配置说明

### 环境变量

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| MYSQL_HOST | localhost | MySQL主机地址 |
| MYSQL_PORT | 3307 | MySQL端口（本地开发使用3307，Docker内部使用3306） |
| MYSQL_DATABASE | word_translation | 数据库名 |
| MYSQL_USERNAME | root | 数据库用户名 |
| MYSQL_PASSWORD | root123456 | 数据库密码 |
| FILE_UPLOAD_PATH | /app/uploads | 文件上传路径 |

### Deepseek API配置

登录后通过接口 `PUT /api/user/api-key` 设置API密钥即可使用Deepseek翻译功能。

## 自动化测试

### 测试环境准备

```bash
# 安装Python测试依赖
pip install requests openpyxl python-docx
```

### 运行测试

```bash
# 1. 确保服务已启动
docker-compose up -d

# 2. 等待服务就绪（约20秒）

# 3. 运行测试脚本
cd backend
python test_api.py
```

### 测试覆盖

测试脚本 `backend/test_api.py` 覆盖以下18个API接口：

**用户模块（4个）**
- 用户注册
- 用户登录
- 获取用户信息
- 更新API密钥

**术语库模块（6个）**
- 新增术语
- 分页查询术语
- 更新术语
- 导入术语库（Excel）
- 导出术语库
- 删除术语

**翻译任务模块（8个）**
- 上传待翻译文件
- 获取任务列表
- 获取任务详情
- 开始翻译任务
- 获取翻译进度
- 获取翻译历史
- 下载翻译文件
- 下载术语文件

### 测试结果示例

```
============================================================
  测试结果汇总
============================================================
  总计: 18 个测试
  通过: 18
  失败: 0

============================================================
  ALL TESTS PASSED!
============================================================
```

### 环境变量

| 变量名 | 默认值 | 说明 |
|--------|--------|------|
| API_BASE_URL | http://localhost:8080 | API服务地址 |

## License

MIT License
