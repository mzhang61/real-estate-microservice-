# 1) 运行镜像（JRE 即可）
FROM eclipse-temurin:21-jre
WORKDIR /app

# 2) 把已打包好的可执行 jar 复制进来
#   先在仓库根执行: mvn -DskipTests package
#   确保 target 里有 xxx.jar
COPY target/*.jar app.jar

# 3) 暴露端口（按你的服务端口来）
EXPOSE 8081

# 4) 运行
ENTRYPOINT ["java","-jar","/app/app.jar"]