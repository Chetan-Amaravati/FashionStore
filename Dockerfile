# ==============================================================================
# Stage 1: Build & package FashionStore.war with Maven & Eclipse Temurin JDK 21
# ==============================================================================
FROM maven:3.9.9-eclipse-temurin-21 AS builder

WORKDIR /workspace
COPY pom.xml .
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests


# ==============================================================================
# Stage 2: Production runtime on Apache Tomcat 10.1 (JRE 21), non-root user
# ==============================================================================
FROM tomcat:10.1-jre21-temurin-jammy

RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && rm -rf /usr/local/tomcat/webapps/*

# Enable RemoteIpValve so X-Forwarded-Proto (https/wss) and X-Forwarded-For work behind cloud proxies
RUN sed -i 's|</Engine>|  <Valve className="org.apache.catalina.valves.RemoteIpValve" internalProxies=".*" remoteIpHeader="x-forwarded-for" protocolHeader="x-forwarded-proto" protocolHeaderHttpsValue="https" />\n    </Engine>|' \
        /usr/local/tomcat/conf/server.xml

# Create non-root runtime user and persistent upload directory
RUN groupadd -r fashionstore && useradd -r -g fashionstore -d /usr/local/tomcat -s /sbin/nologin fashionstore \
    && mkdir -p /app/uploads /usr/local/tomcat/logs /usr/local/tomcat/temp /usr/local/tomcat/work \
    && chown -R fashionstore:fashionstore /usr/local/tomcat /app/uploads

COPY --from=builder --chown=fashionstore:fashionstore /workspace/target/FashionStore.war /usr/local/tomcat/webapps/ROOT.war

ENV UPLOAD_DIR=/app/uploads \
    CATALINA_OPTS="-XX:+UseContainerSupport -XX:MaxRAMPercentage=75.0 -Djava.security.egd=file:/dev/./urandom"

EXPOSE 8080

HEALTHCHECK --interval=30s --timeout=5s --start-period=45s --retries=3 \
    CMD curl -fsS http://localhost:8080/ready || exit 1

USER fashionstore

CMD ["catalina.sh", "run"]
