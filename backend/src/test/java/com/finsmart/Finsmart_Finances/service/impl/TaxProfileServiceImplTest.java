package com.finsmart.Finsmart_Finances.service.impl;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.modelmapper.ModelMapper;

import com.finsmart.Finsmart_Finances.dto.TaxProfileDTO;
import com.finsmart.Finsmart_Finances.model.TaxProfile;
import com.finsmart.Finsmart_Finances.repository.TaxProfileRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;

@ExtendWith(MockitoExtension.class)
class TaxProfileServiceImplTest {

    @Mock private TaxProfileRepository taxRepo;
    @Mock private UserRepository userRepo;

    private TaxProfileServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TaxProfileServiceImpl(taxRepo, new ModelMapper(), userRepo);
    }

    @Test
    void calculateIndianNewRegimeTax_appliesSection87ARebateUpTo7Lakhs() {
        assertEquals(0.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(0.0));
        assertEquals(0.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(500000.0));
        assertEquals(0.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(700000.0));
    }

    @Test
    void calculateIndianNewRegimeTax_computesExactFY2024_25ProgressiveSlabsWith4PercentCess() {
        // 8L -> (20,000 + 10,000) * 1.04 = 31,200
        assertEquals(31200.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(800000.0));
        // 10L -> (20,000 + 30,000) * 1.04 = 52,000
        assertEquals(52000.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(1000000.0));
        // 12L -> (50,000 + 30,000) * 1.04 = 83,200
        assertEquals(83200.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(1200000.0));
        // 15L -> (80,000 + 60,000) * 1.04 = 1,45,600
        assertEquals(145600.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(1500000.0));
        // 16L -> (1,40,000 + 30,000) * 1.04 = 1,76,800
        assertEquals(176800.0, TaxProfileServiceImpl.calculateIndianNewRegimeTax(1600000.0));
    }

    @Test
    void saveTaxProfile_rejectsNegativeIncomeAndPreservesDeductions() {
        TaxProfile neg = new TaxProfile();
        neg.setAnnualIncome(-5000.0);
        assertThrows(IllegalArgumentException.class, () -> service.saveTaxProfile(neg));

        TaxProfile valid = new TaxProfile();
        valid.setAnnualIncome(1000000.0);
        valid.setDeductions(50000.0);
        when(taxRepo.save(any(TaxProfile.class))).thenAnswer(inv -> inv.getArgument(0));

        TaxProfileDTO saved = service.saveTaxProfile(valid);
        assertEquals(52000.0, saved.getTaxPaid());
        assertEquals(50000.0, valid.getDeductions());
    }
}
