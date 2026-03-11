package com.rim.tms.auth.model;

import lombok.Data;

@Data
public class RefreshTokenRequest {
    private String refreshToken;
}
