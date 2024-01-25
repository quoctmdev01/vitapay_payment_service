#!/bin/sh
java -jar -Dspring.profiles.active=local target/vitapay-payment-service-0.0.1-SNAPSHOT.jar
# mvn spring-boot:run