package com.finsmart.Finsmart_Finances.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import com.finsmart.Finsmart_Finances.dto.IncomeDTO;
import com.finsmart.Finsmart_Finances.model.Income;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.IncomeRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class IncomeServiceImplTest {

    @Mock private IncomeRepository incomeRepo;
    @Mock private UserRepository userRepo;

    private IncomeServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new IncomeServiceImpl(incomeRepo, userRepo, new ModelMapper());
    }

    @Test
    void setOrUpdateIncome_rejectsNegativeNaNAndInfinite() {
        assertThrows(IllegalArgumentException.class, () -> service.setOrUpdateIncome(1L, -100));
        assertThrows(IllegalArgumentException.class, () -> service.setOrUpdateIncome(1L, Double.NaN));
        assertThrows(IllegalArgumentException.class, () -> service.setOrUpdateIncome(1L, Double.POSITIVE_INFINITY));
        verify(incomeRepo, never()).save(any());
    }

    @Test
    void setOrUpdateIncome_savesValidIncome() {
        User u = new User();
        u.setId(1L);
        when(incomeRepo.findByUserId(1L)).thenReturn(null);
        when(userRepo.findById(1L)).thenReturn(Optional.of(u));
        when(incomeRepo.save(any(Income.class))).thenAnswer(inv -> {
            Income inc = inv.getArgument(0);
            inc.setId(99L);
            return inc;
        });

        IncomeDTO dto = service.setOrUpdateIncome(1L, 50000.0);
        assertEquals(99L, dto.getId());
        assertEquals(50000.0, dto.getAmount());
        assertEquals(1L, dto.getUserId());
    }
}
