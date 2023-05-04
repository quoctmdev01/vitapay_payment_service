#!/bin/sh
sudo /usr/bin/java -Dspring.profiles.active=dev -jar target/provider-gateway-0.0.1-SNAPSHOT.jar
# mvn spring-boot:run