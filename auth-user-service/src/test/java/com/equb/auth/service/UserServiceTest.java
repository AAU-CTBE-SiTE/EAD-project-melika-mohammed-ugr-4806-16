package com.equb.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import com.equb.auth.dto.PageResponse;
import com.equb.auth.dto.UserResponse;
import com.equb.auth.entity.Role;
import com.equb.auth.entity.User;
import com.equb.auth.repository.UserRepository;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;

@ExtendWith(MockitoExtension.class)
class UserServiceTest {

    // Page 1 is the second page, because pages start at 0.
    private static final PageRequest SECOND_PAGE = PageRequest.of(1, 2, Sort.by("id"));

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private UserService userService;

    @Test
    void withoutARoleItReturnsOnePageOfAllUsers() {
        when(userRepository.findAll(SECOND_PAGE)).thenReturn(
                new PageImpl<>(List.of(new User("dawit", "hash", Role.USER)), SECOND_PAGE, 3));

        PageResponse<UserResponse> result = userService.findUsers(null, 1, 2);

        assertThat(result.content()).extracting(UserResponse::username).containsExactly("dawit");
        assertThat(result.page()).isEqualTo(1);
        assertThat(result.size()).isEqualTo(2);
        assertThat(result.totalElements()).isEqualTo(3);
        assertThat(result.totalPages()).isEqualTo(2);
    }

    @Test
    void withARoleItReturnsOnlyThatRole() {
        when(userRepository.findByRole(Role.ADMIN, SECOND_PAGE)).thenReturn(
                new PageImpl<>(List.of(new User("admin", "hash", Role.ADMIN)), SECOND_PAGE, 3));

        PageResponse<UserResponse> result = userService.findUsers(Role.ADMIN, 1, 2);

        assertThat(result.content()).extracting(UserResponse::username).containsExactly("admin");
    }
}
