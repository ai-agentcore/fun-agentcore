# 本地已打好 JAR 时使用（路径相对仓库根目录）。
# 构建：docker build -t funagent:latest .
# 运行：docker run --rm -p 8080:8080 -e DB_HOST=... funagent:latest

FROM mirrors-ssl.aliyuncs.com/openjdk:17
WORKDIR /app

COPY funagent-server/target/funagent-server-1.0-SNAPSHOT.jar app.jar

EXPOSE 8080
ENV JAVA_OPTS=""
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
