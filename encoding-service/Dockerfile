


FROM eclipse-temurin:17-jdk

RUN apt-get update && \
    apt-get install -y ffmpeg && \
    apt-get clean

WORKDIR /app

COPY . .

RUN chmod +x mvnw

RUN ./mvnw clean package -DskipTests

EXPOSE 8083

CMD ["java","-jar","target/encoding-service-0.0.1-SNAPSHOT.jar"]