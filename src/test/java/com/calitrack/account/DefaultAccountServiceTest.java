package com.calitrack.account;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;

class DefaultAccountServiceTest {

    private static final UUID USER = UUID.randomUUID();

    private final AccountRepository repo = mock(AccountRepository.class);
    private final DefaultAccountService service = new DefaultAccountService(repo);

    @Test
    void deleteRemovesTheUser() {
        when(repo.deleteUser(USER)).thenReturn(true);

        service.delete(USER);

        verify(repo).deleteUser(USER);
    }

    @Test
    void deleteAnswers401WhenTheAccountIsAlreadyGone() {
        when(repo.deleteUser(USER)).thenReturn(false);

        assertThatThrownBy(() -> service.delete(USER))
                .isInstanceOfSatisfying(ApiException.class,
                        e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.UNAUTHORIZED));
    }
}
