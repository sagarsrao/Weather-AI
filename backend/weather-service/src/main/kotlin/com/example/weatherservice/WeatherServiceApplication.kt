package com.example.weatherservice

//This class is the main initialization class, this will initialize all the components
import org.springframework.boot.autoconfigure.SpringBootApplication
import org.springframework.boot.runApplication

@SpringBootApplication
class WeatherServiceApplication

fun main(args: Array<String>) {
    runApplication<WeatherServiceApplication>(*args)
}
// boot runs WeatherService Application main which is the starting point of the app,
// spring will look for a HealthController which is usable for a HTTP request and response.
// Tomcat will start the server 8080 local
// when client hits GET REQUEST, Dispatcher servlet will look for request mapping.
//Jackson will process and return JSON object back to the yser
