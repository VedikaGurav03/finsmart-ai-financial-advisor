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

import com.finsmart.Finsmart_Finances.dto.StockTransactionDTO;
import com.finsmart.Finsmart_Finances.model.Stock;
import com.finsmart.Finsmart_Finances.model.StockTransaction;
import com.finsmart.Finsmart_Finances.repository.StockRepository;
import com.finsmart.Finsmart_Finances.repository.StockTransactionRepository;

@ExtendWith(MockitoExtension.class)
class StockTransactionServiceImplTest {

    @Mock private StockTransactionRepository txRepo;
    @Mock private StockRepository stockRepo;

    private StockTransactionServiceimpl service;

    @BeforeEach
    void setUp() {
        service = new StockTransactionServiceimpl(txRepo, stockRepo, new ModelMapper());
    }

    @Test
    void addTransaction_rejectsNullOrMissingStockId() {
        assertThrows(IllegalArgumentException.class, () -> service.addtransaction(null));
        assertThrows(IllegalArgumentException.class, () -> service.addtransaction(new StockTransaction()));

        StockTransaction tx = new StockTransaction();
        tx.setStock(new Stock());
        assertThrows(IllegalArgumentException.class, () -> service.addtransaction(tx));
    }

    @Test
    void addTransaction_attachesManagedStockAndEnrichesDto() {
        Stock stock = new Stock();
        stock.setId(11L);
        stock.setSymbol("TCS");
        stock.setCurrentPrice(3850.0);

        Stock ref = new Stock();
        ref.setId(11L);
        StockTransaction tx = new StockTransaction();
        tx.setStock(ref);
        tx.setQuantity(5);
        tx.setPurchasePrice(3600.0);
        tx.setTransactionType("BUY");
        tx.setTransactionDate(LocalDate.of(2026, 12, 1));

        when(stockRepo.findById(11L)).thenReturn(Optional.of(stock));
        when(txRepo.save(any(StockTransaction.class))).thenAnswer(inv -> {
            StockTransaction saved = inv.getArgument(0);
            saved.setId(21L);
            return saved;
        });

        StockTransactionDTO dto = service.addtransaction(tx);
        assertEquals("TCS", dto.getSymbol());
        assertEquals(3850.0, dto.getCurrentPrice());
        assertEquals(5, dto.getQuantity());
    }

    @Test
    void getById_throwsWhenTransactionMissing() {
        when(txRepo.findById(999L)).thenReturn(Optional.empty());
        assertThrows(RuntimeException.class, () -> service.getbyid(999L));
    }

    @Test
    void updateTransaction_rejectsMissingStockRefAndUpdatesValid() {
        StockTransaction existing = new StockTransaction();
        existing.setId(21L);
        when(txRepo.findById(21L)).thenReturn(Optional.of(existing));

        assertThrows(IllegalArgumentException.class,
                () -> service.updateTransaction(21L, new StockTransaction()));

        Stock stock = new Stock();
        stock.setId(11L);
        stock.setSymbol("INFY");
        stock.setCurrentPrice(1600.0);

        StockTransaction update = new StockTransaction();
        update.setStock(stock);
        update.setQuantity(10);
        update.setPurchasePrice(1500.0);
        update.setCurrentPrice(1600.0);
        update.setTransactionType("BUY");
        update.setTransactionDate(LocalDate.of(2026, 12, 5));

        when(stockRepo.findById(11L)).thenReturn(Optional.of(stock));
        when(txRepo.save(any(StockTransaction.class))).thenAnswer(inv -> inv.getArgument(0));

        StockTransactionDTO dto = service.updateTransaction(21L, update);
        assertEquals("INFY", dto.getSymbol());
        assertEquals(10, dto.getQuantity());
    }
}
