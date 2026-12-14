package com.finsmart.Finsmart_Finances.service.impl;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

import org.modelmapper.ModelMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.finsmart.Finsmart_Finances.dto.TaxProfileDTO;
import com.finsmart.Finsmart_Finances.exception.ResourceNotFoundException;
import com.finsmart.Finsmart_Finances.exception.ResourceNotPresent;
import com.finsmart.Finsmart_Finances.exception.UserNotfoundException;
import com.finsmart.Finsmart_Finances.model.TaxProfile;
import com.finsmart.Finsmart_Finances.model.User;
import com.finsmart.Finsmart_Finances.repository.TaxProfileRepository;
import com.finsmart.Finsmart_Finances.repository.UserRepository;
import com.finsmart.Finsmart_Finances.service.TaxProfileService;

@Service
public class TaxProfileServiceImpl implements TaxProfileService {

	private static final Logger log = LoggerFactory.getLogger(TaxProfileServiceImpl.class);
	
	private final ModelMapper mm;
	
	@Autowired
    private final TaxProfileRepository taxRepo;
	
	@Autowired
	private final UserRepository userepo;
	

	public TaxProfileServiceImpl(TaxProfileRepository taxRepo, ModelMapper mm, UserRepository userRepository) {
		this.taxRepo = taxRepo;
		this.mm = mm;
		this.userepo = userRepository;
	}
	
	
	private TaxProfileDTO converttodto(TaxProfile tt) {
		return mm.map(tt, TaxProfileDTO.class);
	}
	
	private TaxProfile converttomod(TaxProfileDTO td) {
		return mm.map(td, TaxProfile.class);
	}

	/**
	 * Indian New Tax Regime (FY 2024-25, Budget July 2024) progressive slab calculation
	 * with Section 87A rebate (tax = 0 for taxable income <= Rs. 7,00,000) and 4% cess.
	 */
	public static double calculateIndianNewRegimeTax(double annualIncome) {
		if (Double.isNaN(annualIncome) || Double.isInfinite(annualIncome) || annualIncome < 0) {
			throw new IllegalArgumentException("Annual income cannot be negative");
		}
		if (annualIncome <= 700000.0) {
			return 0.0;
		}
		double tax;
		if (annualIncome <= 1000000.0) {
			tax = 20000.0 + (annualIncome - 700000.0) * 0.10;
		} else if (annualIncome <= 1200000.0) {
			tax = 50000.0 + (annualIncome - 1000000.0) * 0.15;
		} else if (annualIncome <= 1500000.0) {
			tax = 80000.0 + (annualIncome - 1200000.0) * 0.20;
		} else {
			tax = 140000.0 + (annualIncome - 1500000.0) * 0.30;
		}
		return (double) Math.round(tax * 1.04);
	}
	
	@Override
	public TaxProfileDTO saveTaxProfile(TaxProfile taxProfile) {
		if (taxProfile == null) {
			log.warn("Invalid Tax Profile");
			throw new IllegalArgumentException("Invalid Tax Profile");
		}
		double annualIncome = taxProfile.getAnnualIncome();
		double calculatedTax = calculateIndianNewRegimeTax(annualIncome);
		double safeDeductions = taxProfile.getDeductions() > 0 ? taxProfile.getDeductions() : 0.0;

		taxProfile.setDeductions(safeDeductions);
		taxProfile.setTaxPaid(calculatedTax);
		
		return converttodto(taxRepo.save(taxProfile));
	}

	@Override
	public List<TaxProfile> getAll() {
		return taxRepo.findAll();
	}

	@Override
	public Optional<TaxProfile> getById(Long id) {
		return taxRepo.findById(id);
	}

	@Override
	public List<TaxProfileDTO> getByUserId(Long userId) {
		if (userId == null) {
			log.warn("Invalid UserID");
			throw new IllegalArgumentException("Invalid UserID");
		}
		
		if (!userepo.existsById(userId)) {
			log.warn("No user found with ID: {}", userId);
			throw new UserNotfoundException(userId);
		}
		
		List<TaxProfile> taxProfiles = taxRepo.findByUserId(userId);
		if (taxProfiles == null || taxProfiles.isEmpty()) {
			log.info("No tax profiles found for user with UserId: {}", userId);
			return new ArrayList<>();
		}
		
		List<TaxProfileDTO> taxProfileDTOs = taxProfiles.stream()
			.map(this::converttodto)
			.collect(Collectors.toList());
		
		log.info("Found {} Tax Profiles for user with UserId: {}", taxProfileDTOs.size(), userId);
		return taxProfileDTOs;
	}

	@Override
	public void deleteTaxProfile(Long id) {
		if (!taxRepo.existsById(id)) {
			throw new ResourceNotFoundException("Tax Profile", id);
		}
		taxRepo.deleteById(id);
	}

	@Override
	public void deleteTaxProfileOfUser(Long userId) {
		if (userId == null) {
			log.warn("Invalid UserID");
			throw new IllegalArgumentException("Invalid UserID");
		}
		if (!userepo.existsById(userId)) {
			log.warn("No user found with ID: {}", userId);
			throw new UserNotfoundException(userId);
		}
		
		List<TaxProfile> taxProfiles = taxRepo.findByUserId(userId);
		if (taxProfiles == null || taxProfiles.isEmpty()) {
			log.warn("No Tax Profile found of the logged User");
			throw new ResourceNotFoundException("Tax Profile of User with UserId", userId);
		}
		
		TaxProfile taxProfile = taxProfiles.get(0);
		taxRepo.delete(taxProfile);
	}

	@Override
	public User findbyusername(String username) {
		if (username == null) {
			log.warn("Username cannot be NULL");
			throw new IllegalArgumentException("Username cannot be null");
		}
		if (!userepo.existsByUsername(username)) {
			log.warn("No User Found with username");
			throw new ResourceNotPresent("User", username);
		}
		return userepo.findByUsername(username);
	}
}
