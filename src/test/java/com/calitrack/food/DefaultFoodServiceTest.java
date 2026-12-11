package com.calitrack.food;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;

import com.calitrack.common.ApiException;

class DefaultFoodServiceTest {

    private static final UUID USER = UUID.randomUUID();
    private final FoodRepository repo = mock(FoodRepository.class);
    private final DefaultFoodService service = new DefaultFoodService(repo);

    @Test
    void searchTrimsTextAndPassesLimit() {
        when(repo.search(USER, "roti", 20)).thenReturn(List.of());

        service.search(USER, "  roti ", 20);

        verify(repo).search(USER, "roti", 20);
    }

    @Test
    void searchClampsLimit() {
        service.search(USER, "roti", 500);
        service.search(USER, "roti", 0);

        verify(repo).search(USER, "roti", 50);
        verify(repo).search(USER, "roti", 1);
    }

    @Test
    void searchRejectsTooShortText() {
        assertThatThrownBy(() -> service.search(USER, " a ", 20))
                .isInstanceOfSatisfying(ApiException.class, e -> {
                    assertThat(e.getStatus()).isEqualTo(HttpStatus.BAD_REQUEST);
                    assertThat(e.getFieldErrors()).containsKey("q");
                });
        verify(repo, never()).search(any(), any(), anyInt());
    }

    @Test
    void getIs404WhenFoodNotVisible() {
        when(repo.findVisible(USER, 7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.get(USER, 7L))
                .isInstanceOfSatisfying(ApiException.class, e -> assertThat(e.getStatus()).isEqualTo(HttpStatus.NOT_FOUND));
    }
}
