package com.lifegrid.service;

import com.lifegrid.dto.AuthDtos;
import com.lifegrid.dto.SavingsDtos;
import com.lifegrid.entity.SavingsGoal;
import com.lifegrid.entity.User;
import com.lifegrid.exception.BadRequestException;
import com.lifegrid.exception.ConflictException;
import com.lifegrid.repository.SavingsGoalRepository;
import com.lifegrid.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.math.BigDecimal;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SavingsAndAuthServiceTest {

    @Mock SavingsGoalRepository savingsGoals;
    @Mock UserRepository users;
    @Mock PasswordEncoder encoder;

    private SavingsGoal goal(String target, String saved) {
        SavingsGoal g = new SavingsGoal();
        g.setName("Emergency fund");
        g.setTargetAmount(new BigDecimal(target));
        g.setSavedAmount(new BigDecimal(saved));
        return g;
    }

    @Test
    void savingsProgressAddWithdrawAndSet() {
        SavingsGoalService service = new SavingsGoalService(savingsGoals, users);
        SavingsGoal g = goal("10000", "2000");
        when(savingsGoals.findByIdAndUserId(3L, 1L)).thenReturn(Optional.of(g));

        SavingsDtos.Response added = service.adjust(1L, 3L, new SavingsDtos.AdjustRequest(SavingsDtos.Mode.ADD, new BigDecimal("3000")));
        assertThat(added.savedAmount()).isEqualByComparingTo("5000");
        assertThat(added.progressPercent()).isEqualTo(50);
        assertThat(added.remaining()).isEqualByComparingTo("5000");

        SavingsDtos.Response withdrawn = service.adjust(1L, 3L, new SavingsDtos.AdjustRequest(SavingsDtos.Mode.WITHDRAW, new BigDecimal("1000")));
        assertThat(withdrawn.savedAmount()).isEqualByComparingTo("4000");

        SavingsDtos.Response set = service.adjust(1L, 3L, new SavingsDtos.AdjustRequest(SavingsDtos.Mode.SET, new BigDecimal("12000")));
        assertThat(set.progressPercent()).isEqualTo(100);   // capped
        assertThat(set.reached()).isTrue();
        assertThat(set.remaining()).isEqualByComparingTo("0");
    }

    @Test
    void cannotWithdrawMoreThanSaved() {
        SavingsGoalService service = new SavingsGoalService(savingsGoals, users);
        when(savingsGoals.findByIdAndUserId(3L, 1L)).thenReturn(Optional.of(goal("10000", "500")));

        assertThatThrownBy(() -> service.adjust(1L, 3L,
                new SavingsDtos.AdjustRequest(SavingsDtos.Mode.WITHDRAW, new BigDecimal("600"))))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void registrationHashesThePasswordAndLowerCasesTheEmail() {
        AuthService auth = new AuthService(users, encoder);
        when(users.existsByEmail("asha@example.com")).thenReturn(false);
        when(encoder.encode("secret123")).thenReturn("$2a$hash");
        when(users.save(any(User.class))).thenAnswer(inv -> inv.getArgument(0));

        auth.register(new AuthDtos.RegisterRequest("  Asha ", " Asha@Example.com ", "secret123"));

        ArgumentCaptor<User> saved = ArgumentCaptor.forClass(User.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().getEmail()).isEqualTo("asha@example.com");
        assertThat(saved.getValue().getName()).isEqualTo("Asha");
        assertThat(saved.getValue().getPasswordHash()).isEqualTo("$2a$hash").isNotEqualTo("secret123");
        assertThat(saved.getValue().getCurrency()).isEqualTo("INR");
    }

    @Test
    void registeringAnExistingEmailIsAConflict() {
        AuthService auth = new AuthService(users, encoder);
        when(users.existsByEmail("asha@example.com")).thenReturn(true);

        assertThatThrownBy(() -> auth.register(new AuthDtos.RegisterRequest("Asha", "asha@example.com", "secret123")))
                .isInstanceOf(ConflictException.class);
        verify(users, never()).save(any());
    }
}
