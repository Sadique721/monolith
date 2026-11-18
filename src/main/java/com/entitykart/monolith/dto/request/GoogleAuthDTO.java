package com.entitykart.monolith.dto.request;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class GoogleAuthDTO {
    private String idToken;
    private String credential;

    public String getToken() {
        if (credential != null && !credential.isBlank()) {
            return credential.trim();
        }
        return idToken != null ? idToken.trim() : null;
    }
}