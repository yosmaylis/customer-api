package com.yrondon.repository;

import com.yrondon.entity.Customer;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class CustomerRepository implements PanacheRepository<Customer> {

    public List<Customer> findByCountryCode(String countryCode) {
        return list("countryCode", countryCode);
    }

    public boolean existsByEmail(String email) {
        return count("email", email) > 0;
    }

    public boolean existsByEmailAndIdNot(String email, Long id) {
        return count("email = ?1 and id <> ?2", email, id) > 0;
    }
}