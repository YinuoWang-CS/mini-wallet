# 第 1 阶段：用 Maven 把代码打包成一个 jar
FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

# 第 2 阶段：只带运行需要的 JRE 和 jar，镜像更小
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/mini-wallet.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
