FROM eclipse-temurin:21-jdk AS build
WORKDIR /app
COPY src src
RUN mkdir out && javac -d out $(find src -name "*.java")

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/out out
COPY public public
ENV PORT=80
EXPOSE 80
CMD ["java", "-cp", "out", "com.transactionmate.Main"]
