# ---------- Estágio 1: build (tem JDK + Maven, imagem grande) ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app

# Copia só o pom primeiro e baixa as dependências.
# Esta camada fica em cache enquanto o pom.xml não mudar.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline

# Agora copia o código e gera o .jar.
# Os testes rodam na esteira (GitHub Actions), por isso -DskipTests aqui.
COPY src ./src
RUN mvn -B -q package -DskipTests

# ---------- Estágio 2: execução (só JRE, imagem pequena) ----------
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV LANG=C.UTF-8

# Do estágio de build, só o .jar é levado. Maven, código-fonte e
# dependências de teste ficam para trás.
COPY --from=build /app/target/rota-vital.jar app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]