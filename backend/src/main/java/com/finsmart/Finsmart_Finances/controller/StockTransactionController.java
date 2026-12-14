package com.finsmart.Finsmart_Finances.controller;

import java.util.List;
import java.util.Optional;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.CrossOrigin;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.finsmart.Finsmart_Finances.dto.StockTransactionDTO;
import com.finsmart.Finsmart_Finances.model.StockTransaction;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.UserRepository;
import com.finsmart.Finsmart_Finances.service.StockTransactionService;

@RestController
@RequestMapping("/stock-transactions")
@CrossOrigin(origins = "http://localhost:3000", allowCredentials = "true")
public class StockTransactionController {

    private static final Logger logger = LoggerFactory.getLogger(StockTransactionController.class);
    private final StockTransactionService stockTransactionService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private com.finsmart.Finsmart_Finances.repository.StockRepository stockRepository;
    @Autowired
    private com.finsmart.Finsmart_Finances.repository.StockTransactionRepository stockTransactionRepository;

    @Autowired
    public StockTransactionController(StockTransactionService stockTransactionService) {
        this.stockTransactionService = stockTransactionService;
    }

    private boolean isOwnedBy(StockTransaction tx, User user) {
        if (tx == null || user == null) return false;
        if (tx.getUser() != null && user.getId().equals(tx.getUser().getId())) return true;
        return tx.getStock() != null && tx.getStock().getUser() != null && user.getId().equals(tx.getStock().getUser().getId());
    }

    // POST: Add new transaction
    @PostMapping
    public org.springframework.http.ResponseEntity<StockTransactionDTO> createTransaction(@RequestBody StockTransaction stockTransaction, Authentication authen) {
        User user = userRepository.findByUsername(authen.getName());
        if (stockTransaction == null || stockTransaction.getStock() == null || stockTransaction.getStock().getId() == null) {
            throw new IllegalArgumentException("Valid stock reference with id is required");
        }
        var stockOpt = stockRepository.findById(stockTransaction.getStock().getId())
            .filter(s -> s.getUser() != null && user.getId().equals(s.getUser().getId()));
        if (stockOpt.isEmpty()) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        stockTransaction.setUser(user);
        return org.springframework.http.ResponseEntity.ok(stockTransactionService.addtransaction(stockTransaction));
    }

    // GET: Get all transactions for authenticated user
    @GetMapping
    public List<StockTransactionDTO> getAllTransactions(Authentication authen) {
        User user = userRepository.findByUsername(authen.getName());
        List<Long> ownedIds = stockTransactionRepository.findAll().stream()
            .filter(tx -> isOwnedBy(tx, user))
            .map(StockTransaction::getId)
            .toList();
        return stockTransactionService.getalltrans().stream()
            .filter(dto -> ownedIds.contains(dto.getId()))
            .toList();
    }

    // GET: Get transaction by ID (owner only)
    @GetMapping("/{id}")
    public org.springframework.http.ResponseEntity<StockTransactionDTO> getTransactionById(@PathVariable Long id, Authentication authen) {
        User user = userRepository.findByUsername(authen.getName());
        boolean owned = stockTransactionRepository.findById(id).map(tx -> isOwnedBy(tx, user)).orElse(false);
        if (!owned) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        return stockTransactionService.getbyid(id)
            .map(org.springframework.http.ResponseEntity::ok)
            .orElseGet(() -> org.springframework.http.ResponseEntity.notFound().build());
    }

    // DELETE: Delete transaction by ID (owner only)
    @DeleteMapping("/{id}")
    public org.springframework.http.ResponseEntity<Void> deleteTransaction(@PathVariable Long id, Authentication authen) {
        User user = userRepository.findByUsername(authen.getName());
        boolean owned = stockTransactionRepository.findById(id).map(tx -> isOwnedBy(tx, user)).orElse(false);
        if (!owned) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        stockTransactionService.deletebyid(id);
        return org.springframework.http.ResponseEntity.ok().build();
    }

    @PutMapping("/{id}")
    public org.springframework.http.ResponseEntity<StockTransactionDTO> updateTransaction(@PathVariable Long id, @RequestBody StockTransaction stockTransaction, Authentication authen) {
        User user = userRepository.findByUsername(authen.getName());
        boolean owned = stockTransactionRepository.findById(id).map(tx -> isOwnedBy(tx, user)).orElse(false);
        if (!owned) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        if (stockTransaction == null || stockTransaction.getStock() == null || stockTransaction.getStock().getId() == null) {
            throw new IllegalArgumentException("Valid stock reference with id is required");
        }
        boolean ownsTargetStock = stockRepository.findById(stockTransaction.getStock().getId())
            .map(s -> s.getUser() != null && user.getId().equals(s.getUser().getId()))
            .orElse(false);
        if (!ownsTargetStock) {
            return org.springframework.http.ResponseEntity.notFound().build();
        }
        stockTransaction.setUser(user);
        return org.springframework.http.ResponseEntity.ok(stockTransactionService.updateTransaction(id, stockTransaction));
    }
}
