package com.funagent.controller;

import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.io.IOException;

/**
 * 前后端一体：首页重定向与静态入口页。
 * - /、空路径 -> 重定向到 /user/#/login（主应用登录页）
 * - /user、/user/ -> 主应用（开发者端）index.html
 * - /admin、/admin/ -> 管理后台 index.html
 */
@Controller
public class StaticPageController {

    /** 首页重定向到主应用登录页 */
    @GetMapping(value = {"/", ""})
    public String indexRedirect() {
        return "redirect:/user/#/login";
    }

    @GetMapping(value = {"/user", "/user/"})
    public ResponseEntity<Resource> userIndex() throws IOException {
        Resource index = new ClassPathResource("static/user/index.html");
        if (!index.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(index);
    }

    @GetMapping(value = {"/admin", "/admin/"})
    public ResponseEntity<Resource> adminIndex() throws IOException {
        Resource index = new ClassPathResource("static/admin/index.html");
        if (!index.exists()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(index);
    }
}
