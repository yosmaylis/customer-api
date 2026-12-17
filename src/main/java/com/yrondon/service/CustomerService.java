package com.yrondon.service;

import com.yrondon.dto.CreateCustomerRequest;
import com.yrondon.dto.CustomerResponse;
import com.yrondon.dto.UpdateCustomerRequest;
import com.yrondon.entity.Customer;
import com.yrondon.exception.CustomerNotFoundException;
import com.yrondon.exception.DuplicateEmailException;
import com.yrondon.repository.CustomerRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.transaction.Transactional;

import java.util.List;

@ApplicationScoped
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final CountryService countryService;

    public CustomerService(CustomerRepository customerRepository, CountryService countryService) {
        this.customerRepository = customerRepository;
        this.countryService = countryService;
    }

    @Transactional
    public CustomerResponse create(CreateCustomerRequest request) {
        String email = normalizeEmail(request.email());
        if (customerRepository.existsByEmail(email)) {
            throw new DuplicateEmailException(email);
        }

        String countryCode = normalizeCountryCode(request.countryCode());
        String demonym = countryService.getDemonym(countryCode);

        Customer customer = new Customer();
        customer.setFirstName(request.firstName().trim());
        customer.setMiddleName(trimToNull(request.middleName()));
        customer.setLastName(request.lastName().trim());
        customer.setSecondLastName(trimToNull(request.secondLastName()));
        customer.setEmail(email);
        customer.setAddress(request.address().trim());
        customer.setPhone(request.phone().trim());
        customer.setCountryCode(countryCode);
        customer.setDemonym(demonym);

        customerRepository.persist(customer);
        return CustomerResponse.from(customer);
    }

    public List<CustomerResponse> findAll() {
        return customerRepository.listAll().stream()
                .map(CustomerResponse::from)
                .toList();
    }

    public List<CustomerResponse> findByCountry(String countryCode) {
        return customerRepository.findByCountryCode(normalizeCountryCode(countryCode)).stream()
                .map(CustomerResponse::from)
                .toList();
    }

    public CustomerResponse findById(Long id) {
        return CustomerResponse.from(getExistingCustomer(id));
    }

    @Transactional
    public CustomerResponse update(Long id, UpdateCustomerRequest request) {
        Customer customer = getExistingCustomer(id);

        String email = trimToNull(request.email());
        if (email != null) {
            email = normalizeEmail(email);
            if (customerRepository.existsByEmailAndIdNot(email, id)) {
                throw new DuplicateEmailException(email);
            }
            customer.setEmail(email);
        }

        String address = trimToNull(request.address());
        if (address != null) {
            customer.setAddress(address);
        }

        String phone = trimToNull(request.phone());
        if (phone != null) {
            customer.setPhone(phone);
        }

        String countryCode = trimToNull(request.countryCode());
        if (countryCode != null) {
            countryCode = normalizeCountryCode(countryCode);
            if (!countryCode.equals(customer.getCountryCode())) {
                customer.setDemonym(countryService.getDemonym(countryCode));
                customer.setCountryCode(countryCode);
            }
        }

        return CustomerResponse.from(customer);
    }

    @Transactional
    public void delete(Long id) {
        boolean deleted = customerRepository.deleteById(id);
        if (!deleted) {
            throw new CustomerNotFoundException(id);
        }
    }

    private Customer getExistingCustomer(Long id) {
        return customerRepository.findByIdOptional(id)
                .orElseThrow(() -> new CustomerNotFoundException(id));
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase();
    }

    private String normalizeCountryCode(String countryCode) {
        return countryCode.trim().toUpperCase();
    }

    private String trimToNull(String value) {
        if (value == null) {
            return null;
        }
        String trimmed = value.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}