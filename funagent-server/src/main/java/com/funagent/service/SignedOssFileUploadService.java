package com.funagent.service;

import com.funagent.core.exception.OssFileUploadException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import lombok.SneakyThrows;
import org.apache.http.Header;
import org.apache.http.client.config.RequestConfig;
import org.apache.http.client.methods.HttpPut;
import org.apache.http.entity.InputStreamEntity;
import org.apache.http.impl.client.HttpClients;
import org.apache.http.util.EntityUtils;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

/** Streams files to the URL and headers issued by AgentCore, without browser credentials. */
@Service
public class SignedOssFileUploadService {
    @SneakyThrows
    public void transfer(String uploadUrl, Map<String, String> headers, MultipartFile file) {
        HttpPut put = new HttpPut(uploadUrl);
        headers.forEach(put::setHeader);
        RequestConfig config = RequestConfig.custom().setConnectTimeout(30_000)
                .setConnectionRequestTimeout(30_000).setSocketTimeout(120_000).setNormalizeUri(false).build();
        try (var client = HttpClients.custom().setDefaultRequestConfig(config)
                        .disableAutomaticRetries().disableRedirectHandling().disableCookieManagement().build();
                InputStream contents = file.getInputStream()) {
            put.setEntity(new InputStreamEntity(contents, file.getSize()));
            try (var response = client.execute(put)) {
                int status = response.getStatusLine().getStatusCode();
                if (status < 200 || status >= 300) {
                    Header requestId = response.getFirstHeader("x-oss-request-id");
                    String body = response.getEntity() == null ? response.getStatusLine().toString()
                            : EntityUtils.toString(response.getEntity(), StandardCharsets.UTF_8);
                    throw new OssFileUploadException(status, body, requestId == null ? null : requestId.getValue());
                }
                EntityUtils.consume(response.getEntity());
            }
        }
    }
}
