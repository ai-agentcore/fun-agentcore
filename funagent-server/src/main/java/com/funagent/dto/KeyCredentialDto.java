package com.funagent.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class KeyCredentialDto {

    private String accessKey;
    private String accessSecret;
    private String stsToken;
}
