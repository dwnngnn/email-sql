# Stage 1: Build WAR bang Maven + JDK 21
FROM maven:3.9.9-eclipse-temurin-21 AS build

WORKDIR /app

# Copy pom.xml truoc de tan dung Docker layer cache cho dependencies
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copy ma nguon va dong goi file .war
COPY src ./src
RUN mvn clean package -DskipTests -B

# Stage 2: Chay tren Apache Tomcat 9 + JDK 21
FROM tomcat:9.0-jdk21-temurin

# Xoa cac ung dung mac dinh cua Tomcat
RUN rm -rf /usr/local/tomcat/webapps/*

# Copy PostgreSQL JDBC Driver vao lib/ cua Tomcat 9 cho Connection Pool (DBCP 2)
COPY --from=build /root/.m2/repository/org/postgresql/postgresql/42.7.4/postgresql-42.7.4.jar /usr/local/tomcat/lib/

# Deploy ung dung duoi ten ROOT.war de truy cap truc tiep tai /
COPY --from=build /app/target/emailsql.war /usr/local/tomcat/webapps/ROOT.war

# Copy script khoi dong doc bien moi truong Render (PORT, DB_URL, DB_USER, DB_PASSWORD)
COPY docker-entrypoint.sh /usr/local/bin/docker-entrypoint.sh
RUN sed -i 's/\r$//' /usr/local/bin/docker-entrypoint.sh \
    && chmod +x /usr/local/bin/docker-entrypoint.sh

EXPOSE 8080

ENTRYPOINT ["/usr/local/bin/docker-entrypoint.sh"]
