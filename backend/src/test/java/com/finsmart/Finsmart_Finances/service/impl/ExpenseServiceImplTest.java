package com.finsmart.Finsmart_Finances.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import com.finsmart.Finsmart_Finances.dto.ExpenseDTO;
import com.finsmart.Finsmart_Finances.exception.ResourceNotFoundException;
import com.finsmart.Finsmart_Finances.exception.UserNotfoundException;
import com.finsmart.Finsmart_Finances.model.Expense;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.ExpenseRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class ExpenseServiceImplTest {

    @Mock private ExpenseRepository expRepo;
    @Mock private UserRepository userRepo;

    private ExpenseServiceImpl service;
    private User user;

    @BeforeEach
    void setUp() {
        service = new ExpenseServiceImpl(expRepo, new ModelMapper(), userRepo);
        user = new User();
        user.setId(5L);
        user.setUsername("vedika");
    }

    @Test
    void createExpense_savesAndMapsDto() {
        Expense e = new Expense();
        e.setId(1L);
        e.setAmount(4500.0);
        e.setCategory("Food");
        e.setExpenseDate(LocalDate.of(2026, 12, 10));
        e.setUser(user);

        when(expRepo.save(e)).thenReturn(e);

        ExpenseDTO dto = service.createExpense(e);
        assertEquals(4500.0, dto.getAmount());
        assertEquals("Food", dto.getCategory());
    }

    @Test
    void createExpense_rejectsNullExpense() {
        assertThrows(IllegalArgumentException.class, () -> service.createExpense(null));
    }

    @Test
    void deleteExpense_rejectsInvalidIdAndMissingRecord() {
        assertThrows(IllegalArgumentException.class, () -> service.deleteexpense(0L));
        assertThrows(IllegalArgumentException.class, () -> service.deleteexpense(-1L));

        when(expRepo.existsById(99L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.deleteexpense(99L));
    }

    @Test
    void getByMonthAndUser_validatesInputsAndReturnsExpenses() {
        assertThrows(IllegalArgumentException.class, () -> service.getByMonthAndUser(-1, 2026, 5L));
        assertThrows(IllegalArgumentException.class, () -> service.getByMonthAndUser(12, -2026, 5L));

        when(userRepo.existsById(99L)).thenReturn(false);
        assertThrows(UserNotfoundException.class, () -> service.getByMonthAndUser(12, 2026, 99L));

        Expense e = new Expense();
        e.setId(2L);
        e.setAmount(6200.0);
        e.setCategory("Rent");
        e.setExpenseDate(LocalDate.of(2026, 12, 1));
        when(userRepo.existsById(5L)).thenReturn(true);
        when(expRepo.findByMonthAndUserId(12, 2026, 5L)).thenReturn(List.of(e));

        List<ExpenseDTO> list = service.getByMonthAndUser(12, 2026, 5L);
        assertEquals(1, list.size());
        assertEquals("Rent", list.get(0).getCategory());
    }

    @Test
    void getByMonthRangeAndUser_filtersWithinRangeAndRejectsInvalidRange() {
        assertThrows(IllegalArgumentException.class, () -> service.getByMonthRangeAndUser(10, 5, 2026, 5L));
        assertThrows(IllegalArgumentException.class, () -> service.getByMonthRangeAndUser(0, 12, 2026, 5L));

        Expense nov = new Expense();
        nov.setAmount(30000);
        nov.setCategory("Trip");
        nov.setExpenseDate(LocalDate.of(2026, 11, 18));

        Expense oct = new Expense();
        oct.setAmount(1000);
        oct.setCategory("Food");
        oct.setExpenseDate(LocalDate.of(2026, 10, 5));

        when(userRepo.existsById(5L)).thenReturn(true);
        when(expRepo.findByUserId(5L)).thenReturn(List.of(nov, oct));

        List<ExpenseDTO> list = service.getByMonthRangeAndUser(11, 12, 2026, 5L);
        assertEquals(1, list.size());
        assertEquals("Trip", list.get(0).getCategory());
    }

    @Test
    void updateExpense_updatesOwnedExpenseAndRejectsMissing() {
        when(userRepo.existsById(5L)).thenReturn(true);
        when(expRepo.findByIdAndUserId(99L, 5L)).thenReturn(null);
        ExpenseDTO req = new ExpenseDTO();
        req.setAmount(2500.0);
        req.setCategory("Utilities");
        req.setExpenseDate(LocalDate.of(2026, 12, 12));

        assertThrows(ResourceNotFoundException.class, () -> service.updateExpense(99L, req, 5L));

        Expense existing = new Expense();
        existing.setId(3L);
        existing.setAmount(1000.0);
        existing.setCategory("Food");
        when(expRepo.findByIdAndUserId(3L, 5L)).thenReturn(existing);
        when(expRepo.save(any(Expense.class))).thenAnswer(inv -> inv.getArgument(0));

        ExpenseDTO updated = service.updateExpense(3L, req, 5L);
        assertEquals(2500.0, updated.getAmount());
        assertEquals("Utilities", updated.getCategory());
    }
}
