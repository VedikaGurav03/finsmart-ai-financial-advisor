package com.finsmart.Finsmart_Finances.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.security.Principal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;

import com.finsmart.Finsmart_Finances.dto.ExpenseDTO;
import com.finsmart.Finsmart_Finances.dto.TaxProfileDTO;
import com.finsmart.Finsmart_Finances.model.Stock;
import com.finsmart.Finsmart_Finances.model.TaxProfile;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.TaxProfileRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;
import com.finsmart.Finsmart_Finances.service.ExpenseService;
import com.finsmart.Finsmart_Finances.service.StockService;
import com.finsmart.Finsmart_Finances.service.TaxProfileService;

@ExtendWith(MockitoExtension.class)
class OwnershipControllersTest {

    @Mock private ExpenseService expenseService;
    @Mock private StockService stockService;
    @Mock private UserRepository userRepository;
    @Mock private TaxProfileService taxProfileService;
    @Mock private TaxProfileRepository taxProfileRepository;
    @Mock private Authentication auth;
    @Mock private Principal principal;

    private User makeUser(Long id, String username) {
        User u = new User();
        u.setId(id);
        u.setUsername(username);
        return u;
    }

    @Test
    void expenseController_deleteBlocksCrossUserAndAllowsOwner() {
        ExpenseController controller = new ExpenseController(expenseService);
        User userB = makeUser(2L, "userB");
        when(auth.getName()).thenReturn("userB");
        when(expenseService.findusingusername("userB")).thenReturn(userB);
        when(expenseService.getByIdandUser(10L, 2L)).thenReturn(null);

        ResponseEntity<Void> forbidden = controller.del(10L, auth);
        assertEquals(HttpStatus.NOT_FOUND, forbidden.getStatusCode());
        verify(expenseService, never()).deleteexpense(10L);

        when(expenseService.getByIdandUser(11L, 2L)).thenReturn(new ExpenseDTO());
        ResponseEntity<Void> allowed = controller.del(11L, auth);
        assertEquals(HttpStatus.OK, allowed.getStatusCode());
        verify(expenseService).deleteexpense(11L);
    }

    @Test
    void stockController_enforcesOwnershipOnListReadUpdateDelete() {
        StockController controller = new StockController(stockService, userRepository);
        User userA = makeUser(1L, "userA");
        User userB = makeUser(2L, "userB");

        Stock stockA = new Stock();
        stockA.setId(5L);
        stockA.setSymbol("INFY");
        stockA.setUser(userA);

        when(principal.getName()).thenReturn("userB");
        when(userRepository.findByUsername("userB")).thenReturn(userB);
        when(stockService.getAllStocks()).thenReturn(List.of(stockA));
        when(stockService.getStockById(5L)).thenReturn(Optional.of(stockA));

        assertEquals(0, controller.getAll(principal).size());
        assertEquals(HttpStatus.NOT_FOUND, controller.getById(5L, principal).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.update(5L, new Stock(), principal).getStatusCode());
        assertEquals(HttpStatus.NOT_FOUND, controller.delete(5L, principal).getStatusCode());
    }

    @Test
    void taxProfileController_enforcesOwnershipAndAuth() {
        TaxProfileController controller = new TaxProfileController(taxProfileService, taxProfileRepository);
        assertEquals(HttpStatus.UNAUTHORIZED, controller.update(1L, new TaxProfile(), null).getStatusCode());

        User userA = makeUser(1L, "userA");
        User userB = makeUser(2L, "userB");
        TaxProfile profileA = new TaxProfile();
        profileA.setId(1L);
        profileA.setUser(userA);

        when(auth.getName()).thenReturn("userB");
        when(taxProfileService.findbyusername("userB")).thenReturn(userB);
        when(taxProfileRepository.findById(1L)).thenReturn(Optional.of(profileA));
        assertEquals(HttpStatus.NOT_FOUND, controller.update(1L, new TaxProfile(), auth).getStatusCode());

        when(auth.getName()).thenReturn("userA");
        when(taxProfileService.findbyusername("userA")).thenReturn(userA);
        when(taxProfileService.saveTaxProfile(any(TaxProfile.class))).thenReturn(new TaxProfileDTO());
        assertEquals(HttpStatus.OK, controller.update(1L, new TaxProfile(), auth).getStatusCode());
    }
}
