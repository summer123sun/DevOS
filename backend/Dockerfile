# syntax=docker/dockerfile:1
# DevOS 后端镜像：多阶段构建（Maven 打包 → JRE 21 运行时）
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY pom.xml ./
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q -DskipTests package

FROM eclipse-temurin:21-jre
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
ENV TZ=Asia/Shanghai \
    JAVA_OPTS=""
COPY --from=build /build/target/devos-backend-*.jar /app/app.jar
EXPOSE 8080
# 运行期环境变量（由 compose 注入）：DB_URL、DB_USER、DB_PASSWORD、JWT_SECRET、AI_PROVIDER 等
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
