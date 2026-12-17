package com.funagent.controller;

import java.util.Map;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ResponseBody;

/**
 * 存活探测：供负载均衡 / K8s / 容器编排使用，无鉴权。
 */
@Controller
public class HealthController {

    @GetMapping(value = "/health", produces = MediaType.APPLICATION_JSON_VALUE)
    @ResponseBody
    public Map<String, String> health() {
        return Map.of("status", "UP");
    }
}
