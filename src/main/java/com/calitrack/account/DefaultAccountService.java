package com.calitrack.account;

import java.util.UUID;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.calitrack.common.ApiException;

@Service
public class DefaultAccountService implements AccountService {

    private final AccountRepository accounts;

    public DefaultAccountService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    @Transactional
    public void delete(UUID userId) {
        if (!accounts.deleteUser(userId)) {
            throw ApiException.unauthorized("Account no longer exists");
        }
    }
}
