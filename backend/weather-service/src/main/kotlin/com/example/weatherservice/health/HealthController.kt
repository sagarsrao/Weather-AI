package com.example.weatherservice.health

import org.springframework.web.bind.annotation.GetMapping
import org.springframework.web.bind.annotation.RestController

//This class handles http requests, mapping end point and by returning response body.
@RestController
class HealthController {

    @GetMapping("/health")
    fun health(): HealthResponse =
        HealthResponse(
            status = "UP",
            service = "weather-service",
        )
}

data class HealthResponse(
    val status: String,
    val service: String,
)
