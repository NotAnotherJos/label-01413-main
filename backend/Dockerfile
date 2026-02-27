# 多阶段构建 - 编译阶段
# 使用支持 amd64 和 arm64 的基础镜像
FROM maven:3.9-eclipse-temurin-17 AS builder

WORKDIR /build

# 复制pom.xml并下载依赖（利用Docker缓存）
COPY pom.xml .
RUN mvn dependency:go-offline -B

# 复制源代码并编译
COPY src ./src
RUN mvn clean package -DskipTests -B

# 运行阶段 - 使用跨平台基础镜像（支持 amd64 和 arm64）
FROM eclipse-temurin:17-jre

LABEL maintainer="translation-service"
LABEL description="Word Translation Service - 支持Deepseek API和术语库的Word文件翻译服务"

WORKDIR /app

# 创建非root用户
RUN groupadd -r appgroup && useradd -r -g appgroup appuser

# 创建上传目录并设置权限
RUN mkdir -p /app/uploads && \
    chown -R appuser:appgroup /app && \
    chmod -R 755 /app

# 从构建阶段复制jar包
COPY --from=builder /build/target/*.jar app.jar

# 设置jar包权限
RUN chown appuser:appgroup app.jar

# 切换到非root用户
USER appuser

# 暴露端口
EXPOSE 8080

# JVM优化参数
ENV JAVA_OPTS="-Xms512m -Xmx1024m -XX:+UseG1GC -XX:MaxGCPauseMillis=100 -Dfile.encoding=UTF-8"

# 启动命令
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
