package com.calitrack.auth.service;

/** Sends the password-reset code to the user. Delivery problems must not reach the caller's response. */
public interface ResetCodeMailer {

    void send(String email, String code, int validMinutes);
}
