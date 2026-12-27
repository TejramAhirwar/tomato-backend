package com.tomato.tomato_backend.controller;
import org.springframework.web.bind.annotation.*;
import java.util.*;
@RestController
public class HealthController {
    @GetMapping({"/health","/actuator/health","/"})
    public Map<String,Object> health(){ return Map.of("status","UP"); }
}