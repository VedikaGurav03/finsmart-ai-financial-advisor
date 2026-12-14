package com.finsmart.Finsmart_Finances.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finsmart.Finsmart_Finances.dto.StockTransactionDTO;
import com.finsmart.Finsmart_Finances.model.Stock;
import com.finsmart.Finsmart_Finances.model.StockTransaction;
import com.finsmart.Finsmart_Finances.repository.StockRepository;
import com.finsmart.Finsmart_Finances.repository.StockTransactionRepository;
import com.finsmart.Finsmart_Finances.service.StockTransactionService;


@Service
public class StockTransactionServiceimpl implements StockTransactionService{
	
	private StockTransactionRepository stocktransrepo;
	private StockRepository stockrepo;
	private ModelMapper MM;
	

	@Autowired
	public StockTransactionServiceimpl(StockTransactionRepository stocktransrepo, StockRepository stockrepo,
			ModelMapper mM) {
		super();
		this.stocktransrepo = stocktransrepo;
		this.stockrepo = stockrepo;
		MM = mM;
	}
	
	public StockTransactionDTO converttoDTO(StockTransaction u) {
		return MM.map(u, StockTransactionDTO.class);
	}
	
	public StockTransaction converttoEntity(StockTransactionDTO dto) {
		return MM.map(dto, StockTransaction.class);
	}

	private String normalizeAndValidateTransaction(StockTransaction s) {
		if (s == null || s.getStock() == null || s.getStock().getId() == null) {
			throw new IllegalArgumentException("Valid stock reference with id is required");
		}
		if (s.getQuantity() <= 0) {
			throw new IllegalArgumentException("Quantity must be greater than 0");
		}
		if (Double.isNaN(s.getPurchasePrice()) || Double.isInfinite(s.getPurchasePrice()) || s.getPurchasePrice() < 0) {
			throw new IllegalArgumentException("Purchase price cannot be negative");
		}
		if (Double.isNaN(s.getCurrentPrice()) || Double.isInfinite(s.getCurrentPrice()) || s.getCurrentPrice() < 0) {
			throw new IllegalArgumentException("Current price cannot be negative");
		}
		if (s.getTransactionType() == null || s.getTransactionType().trim().isEmpty()) {
			throw new IllegalArgumentException("Transaction type must be BUY or SELL");
		}
		String normalizedType = s.getTransactionType().trim().toUpperCase(Locale.ROOT);
		if (!"BUY".equals(normalizedType) && !"SELL".equals(normalizedType)) {
			throw new IllegalArgumentException("Transaction type must be BUY or SELL");
		}
		return normalizedType;
	}

	private StockTransactionDTO enrichDto(StockTransaction entity, Stock fullStock) {
		StockTransactionDTO dto = converttoDTO(entity);
		dto.setCurrentPrice(fullStock.getCurrentPrice());
		dto.setSymbol(fullStock.getSymbol());
		dto.setStockId(fullStock.getId());
		return dto;
	}

	@Override
	public StockTransactionDTO addtransaction(StockTransaction s) {
	    String normalizedType = normalizeAndValidateTransaction(s);
	    Long stockId = s.getStock().getId();
	    Stock fullStock = stockrepo.findById(stockId)
	        .orElseThrow(() -> new RuntimeException("Stock not found with ID: " + stockId));

	    s.setTransactionType(normalizedType);
	    s.setCurrentPrice(fullStock.getCurrentPrice());
	    s.setStock(fullStock);
	    StockTransaction saved = stocktransrepo.save(s);
	    return enrichDto(saved, fullStock);
	}

	@Override
	public List<StockTransactionDTO> getalltrans() {
	    List<StockTransaction> ss = stocktransrepo.findAll();
	    List<StockTransactionDTO> ssDTO = new ArrayList<>();

	    for (StockTransaction s : ss) {
	        Long stockId = s.getStock().getId();
	        Stock fullStock = stockrepo.findById(stockId)
	            .orElseThrow(() -> new RuntimeException("Stock not found with ID: " + stockId));
	        ssDTO.add(enrichDto(s, fullStock));
	    }

	    return ssDTO;
	}

	@Override
	public Optional<StockTransactionDTO> getbyid(Long id) {
	    StockTransaction s = stocktransrepo.findById(id)
	        .orElseThrow(() -> new RuntimeException("StockTransaction not found with ID: " + id));

	    Long stockId = s.getStock().getId();
	    Stock fullStock = stockrepo.findById(stockId)
	        .orElseThrow(() -> new RuntimeException("Stock not found with ID: " + stockId));

	    return Optional.of(enrichDto(s, fullStock));
	}

	@Override
	public void deletebyid(long id) {
	    stocktransrepo.deleteById(id);
	}

	@Override
	public StockTransactionDTO updateTransaction(Long id, StockTransaction stockTransaction) {
	    StockTransaction existing = stocktransrepo.findById(id)
	        .orElseThrow(() -> new RuntimeException("StockTransaction not found with ID: " + id));
	    String normalizedType = normalizeAndValidateTransaction(stockTransaction);
	    Long stockId = stockTransaction.getStock().getId();
	    Stock fullStock = stockrepo.findById(stockId)
	        .orElseThrow(() -> new RuntimeException("Stock not found with ID: " + stockId));

	    existing.setCurrentPrice(fullStock.getCurrentPrice());
	    existing.setPurchasePrice(stockTransaction.getPurchasePrice());
	    existing.setQuantity(stockTransaction.getQuantity());
	    existing.setTransactionDate(stockTransaction.getTransactionDate());
	    existing.setTransactionType(normalizedType);
	    existing.setStock(fullStock);
	    StockTransaction updated = stocktransrepo.save(existing);
	    return enrichDto(updated, fullStock);
	}

}
