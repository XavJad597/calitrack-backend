package com.calitrack.account;

import java.util.UUID;

public interface AccountService {

    /**
     * Deletes the account with everything the user owns. Foods the user shared with the community
     * stay, without an owner. 401 when the account is already gone.
     */
    void delete(UUID userId);
}
