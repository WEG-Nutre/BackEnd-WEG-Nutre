
# =====================================
# ETAPA 1 - BUILD
# =====================================

FROM maven:3.9.9-eclipse-temurin-21-alpine AS build

WORKDIR /app

# Copia primeiro o arquivo de dependências
COPY pom.xml .

# Baixa as dependências do projeto
RUN mvn dependency:go-offline

# Agora copia o código-fonte
COPY src ./src

# Compila e gera o JAR
RUN mvn clean package -DskipTests


# =====================================
# ETAPA 2 - EXECUÇÃO
# =====================================

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Cria um usuário sem privilégios de root
RUN addgroup -S appgroup && adduser -S db_user_admin -G appgroup

# Copia o JAR com as permissões corretas
COPY --from=build --chown=db_user_admin:appgroup /app/target/*.jar app.jar

# Muda para o usuário comum
USER db_user_admin

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
