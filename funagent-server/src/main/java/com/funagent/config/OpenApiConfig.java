package com.funagent.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.servers.Server;
import java.util.Arrays;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI (Swagger) 配置，用于生成管理员与开发者接口文档与 Swagger UI。
 * 访问地址：/api/funagent/swagger-ui.html
 */
@Configuration
public class OpenApiConfig {

    @Value("${server.port:8080}")
    private String serverPort;

    @Bean
    public OpenAPI funAgentOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("FunAgent 接口文档")
                        .description("FunAgent REST API，包含管理员接口与开发者接口。\n\n"
                                + "【管理员接口】需 ADMIN 角色（/api/manage/**、/api/system/** 等）：\n"
                                + "1. 管理员：登录、登出、概览、版本信息、最新公告\n"
                                + "2. 用户组管理：创建、列表、更新、删除、Workspace 授权、资源授权与配额\n"
                                + "3. 用户管理：创建、列表、详情、更新、禁用/启用、删除、Workspace 授权、资源授权与配额\n"
                                + "4. 管理员设置：管理员详情、修改密码、系统认证配置、SSO、邮件服务、测试邮件\n\n"
                                + "【开发者接口】需 DEVELOPER 角色（/api/developer/**），除登录/注册/退出外均需携带 Token：\n"
                                + "1. 认证：邮箱+密码登录、SSO 登录、用户注册（姓名/邮箱/密码）、退出登录\n"
                                + "2. Workspace：列出当前用户有权访问的 AgentCore Workspace\n"
                                + "3. Agent：ManagedAgent、CustomAgent、ExternalAgent 与聚合列表\n"
                                + "4. 资源：ServiceEndpoint、ModelConnection、Model、Credential、MCP、Skill、MemoryStore 和代码包\n"
                                + "5. 对话：Workspace 隔离的 AG-UI 调用代理、停止生成和本地会话历史")
                        .version("1.0.0")
                        .contact(new Contact().name("FunAgent")))
                .servers(Arrays.asList(
                        new Server().url("http://localhost:" + serverPort).description("本地"),
                        new Server().url("/").description("当前服务")));
    }
}
