package com.finsmart.Finsmart_Finances.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import com.finsmart.Finsmart_Finances.dto.InvestmentGoalDTO;
import com.finsmart.Finsmart_Finances.exception.ResourceNotFoundException;
import com.finsmart.Finsmart_Finances.model.InvestmentGoal;
import com.finsmart.Finsmart_Finances.model.SIPGoal;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.InvestmentGoalRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class InvestmentGoalServiceImplTest {

    @Mock private InvestmentGoalRepository goalRepo;
    @Mock private UserRepository userRepo;

    private InvestmentGoalServiceImpl service;
    private User owner;

    @BeforeEach
    void setUp() {
        service = new InvestmentGoalServiceImpl(goalRepo, new ModelMapper(), userRepo);
        owner = new User();
        owner.setId(1L);
        owner.setUsername("owner");
    }

    @Test
    void converttoDTO_preservesSipAmountDistinctFromTargetAmount() {
        SIPGoal sip = new SIPGoal();
        sip.setId(7L);
        sip.setGoalName("Retirement SIP");
        sip.setTargetAmount(62000.0);
        sip.setIsSIP(true);
        sip.setSipFrequency("MONTHLY");
        sip.setSipamount(1400.0);
        sip.setNextScheduledInvestment(LocalDate.of(2027, 1, 1));
        sip.setUser(owner);

        InvestmentGoalDTO dto = service.converttoDTO(sip);
        assertTrue(dto.getIsSIP());
        assertEquals(62000.0, dto.getTargetAmount());
        assertEquals(1400.0, dto.getSipAmount());
        assertEquals("MONTHLY", dto.getSipFrequency());
    }

    @Test
    void createGoal_rejectsNullAndSavesValidGoal() {
        assertThrows(IllegalArgumentException.class, () -> service.createGoal(null));

        InvestmentGoal goal = new InvestmentGoal();
        goal.setId(2L);
        goal.setGoalName("Emergency Fund");
        goal.setTargetAmount(100000.0);
        goal.setUser(owner);
        when(goalRepo.save(goal)).thenReturn(goal);

        InvestmentGoalDTO saved = service.createGoal(goal);
        assertEquals("Emergency Fund", saved.getGoalName());
        assertFalse(saved.getIsSIP());
        assertEquals(0.0, saved.getSipAmount());
    }

    @Test
    void getGoalByIdAndUser_enforcesOwnership() {
        InvestmentGoal goal = new InvestmentGoal();
        goal.setId(3L);
        goal.setGoalName("Car Fund");
        goal.setUser(owner);
        when(goalRepo.findById(3L)).thenReturn(Optional.of(goal));

        assertTrue(service.getGoalByIdAndUser(3L, 1L).isPresent());
        assertTrue(service.getGoalByIdAndUser(3L, 2L).isEmpty());
    }

    @Test
    void updateGoalForUser_updatesOwnedSipGoalAndRejectsNegativeTarget() {
        SIPGoal sip = new SIPGoal();
        sip.setId(8L);
        sip.setGoalName("Old SIP");
        sip.setTargetAmount(50000.0);
        sip.setIsSIP(true);
        sip.setSipamount(1000.0);
        sip.setUser(owner);
        when(goalRepo.findById(8L)).thenReturn(Optional.of(sip));
        when(goalRepo.save(any(InvestmentGoal.class))).thenAnswer(inv -> inv.getArgument(0));

        InvestmentGoalDTO neg = new InvestmentGoalDTO();
        neg.setTargetAmount(-100.0);
        assertThrows(IllegalArgumentException.class, () -> service.updateGoalForUser(8L, neg, 1L));

        InvestmentGoalDTO edit = new InvestmentGoalDTO();
        edit.setGoalName("Updated SIP");
        edit.setTargetAmount(75000.0);
        edit.setSipAmount(2500.0);
        edit.setSipFrequency("MONTHLY");
        InvestmentGoalDTO updated = service.updateGoalForUser(8L, edit, 1L);

        assertEquals("Updated SIP", updated.getGoalName());
        assertEquals(75000.0, updated.getTargetAmount());
        assertEquals(2500.0, updated.getSipAmount());
    }

    @Test
    void updateGoalForUser_rejectsCrossUserUpdate() {
        InvestmentGoal goal = new InvestmentGoal();
        goal.setId(9L);
        goal.setUser(owner);
        when(goalRepo.findById(9L)).thenReturn(Optional.of(goal));

        assertThrows(ResourceNotFoundException.class,
                () -> service.updateGoalForUser(9L, new InvestmentGoalDTO(), 999L));
    }

    @Test
    void deleteGoal_rejectsMissingRecord() {
        when(goalRepo.existsById(404L)).thenReturn(false);
        assertThrows(ResourceNotFoundException.class, () -> service.deleteGoal(404L));
    }
}
