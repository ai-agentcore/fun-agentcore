package com.funagent.core.exception;

import java.util.regex.Matcher;
import java.util.regex.Pattern;
import lombok.Getter;

/** Retains the original OSS response body, status and request ID. */
@Getter
public class OssFileUploadException extends RuntimeException {
    private static final Pattern ERROR_CODE = Pattern.compile("<Code>([^<]+)</Code>");
    private final int statusCode;
    private final String code;
    private final String requestId;

    public OssFileUploadException(int statusCode, String responseBody, String requestId) {
        super(responseBody);
        this.statusCode = statusCode;
        this.requestId = requestId;
        Matcher match = ERROR_CODE.matcher(responseBody);
        this.code = match.find() ? match.group(1) : String.valueOf(statusCode);
    }
}
