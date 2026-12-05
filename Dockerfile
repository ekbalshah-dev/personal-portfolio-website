FROM eclipse-temurin:21-jdk

WORKDIR /app

COPY backend/Server.java .

RUN javac Server.java

EXPOSE 10000

CMD ["java", "Server"]