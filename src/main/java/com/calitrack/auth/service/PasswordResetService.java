package com.calitrack.auth.service;

/** Forgot-password flow (S02): request a 6-digit code, check it, set a new password. */
public interface PasswordResetService {

    /** Always completes silently, so the response never reveals whether the email has an account. */
    void requestCode(String email);

    /** 400 with "not correct" or "expired" message. A correct code stays valid until it is used or expires. */
    void verifyCode(String email, String code);

    /** Checks the code again, sets the password, ends the code and all sessions of the user. */
    void resetPassword(String email, String code, String newPassword);
}
