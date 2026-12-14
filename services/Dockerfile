FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY docker-maven-settings.xml /root/.m2/settings.xml
COPY . .
RUN mvn -q -DskipTests package

FROM eclipse-temurin:21-jre
WORKDIR /workspace
COPY --from=build /workspace/auth-service/target/auth-service.jar /workspace/auth-service/target/auth-service.jar
COPY --from=build /workspace/file-service/target/file-service.jar /workspace/file-service/target/file-service.jar
COPY --from=build /workspace/notification-service/target/notification-service.jar /workspace/notification-service/target/notification-service.jar
COPY --from=build /workspace/integration-service/target/integration-service.jar /workspace/integration-service/target/integration-service.jar
COPY --from=build /workspace/accounting-service/target/accounting-service.jar /workspace/accounting-service/target/accounting-service.jar
COPY --from=build /workspace/inventory-service/target/inventory-service.jar /workspace/inventory-service/target/inventory-service.jar
COPY --from=build /workspace/trade-service/target/trade-service.jar /workspace/trade-service/target/trade-service.jar
COPY --from=build /workspace/crm-service/target/crm-service.jar /workspace/crm-service/target/crm-service.jar
COPY --from=build /workspace/hr-service/target/hr-service.jar /workspace/hr-service/target/hr-service.jar
COPY --from=build /workspace/automation-office-service/target/automation-office-service.jar /workspace/automation-office-service/target/automation-office-service.jar
COPY --from=build /workspace/billing-service/target/billing-service.jar /workspace/billing-service/target/billing-service.jar
COPY --from=build /workspace/reporting-service/target/reporting-service.jar /workspace/reporting-service/target/reporting-service.jar
COPY --from=build /workspace/support-service/target/support-service.jar /workspace/support-service/target/support-service.jar
COPY --from=build /workspace/blog-service/target/blog-service.jar /workspace/blog-service/target/blog-service.jar
ENV SERVICE_NAME=unknown
