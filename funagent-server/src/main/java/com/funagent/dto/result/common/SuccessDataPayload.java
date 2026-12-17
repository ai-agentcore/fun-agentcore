package com.funagent.dto.result.common;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.UUID;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 业务成功载荷：作为统一 Response 的 data 时，序列化为
 * {"code":"SUCCESS","data":{...},"requestId":"..."}，
 * 与阿里云等接口风格一致。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class SuccessDataPayload<T> {

    private String code = "SUCCESS";

    private T data;

    @JsonProperty("requestId")
    private String requestId;

    public static <T> SuccessDataPayload<T> of(T data) {
        String requestId = UUID.randomUUID().toString().replace("-", "").toUpperCase();
        return new SuccessDataPayload<>("SUCCESS", data, requestId);
    }
}
