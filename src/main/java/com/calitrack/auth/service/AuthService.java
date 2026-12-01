package com.calitrack.auth.service;

import com.calitrack.auth.LoginRequest;
import com.calitrack.auth.RegisterRequest;
import com.calitrack.auth.response.TokenResponse;

/** What the web layer needs from authentication. Controllers depend on this, not on an implementation. */
public interface AuthService {

    /** Creates an account and signs it in. 409 if the email is taken. */
    TokenResponse register(RegisterRequest request);

    /** 401 with the same message for an unknown email and a wrong password. */
    TokenResponse login(LoginRequest request);

    /** Exchanges a refresh token for a new pair; the presented token can not be used again. */
    TokenResponse refresh(String refreshToken);

    /** Ends one session. Never fails: unknown tokens are ignored. */
    void logout(String refreshToken);
}
