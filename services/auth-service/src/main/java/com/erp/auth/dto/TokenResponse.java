// TokenResponse: access and refresh token pair returned after successful login.
package com.erp.auth.dto;

public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn) {
}
