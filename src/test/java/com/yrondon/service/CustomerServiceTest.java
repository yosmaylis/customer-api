package com.yrondon.service;

import com.yrondon.dto.CreateCustomerRequest;
import com.yrondon.dto.CustomerResponse;
import com.yrondon.dto.UpdateCustomerRequest;
import com.yrondon.entity.Customer;
import com.yrondon.exception.CustomerNotFoundException;
import com.yrondon.exception.DuplicateEmailException;
import com.yrondon.exception.InvalidCountryException;
import com.yrondon.repository.CustomerRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CustomerServiceTest {

    @Mock
    CustomerRepository customerRepository;

    @Mock
    CountryService countryService;

    CustomerService customerService;

    @BeforeEach
    void setUp() {
        customerService = new CustomerService(customerRepository, countryService);
    }

    // ---------- create ----------

    @Test
    void create_savesNormalizedCustomerWithDemonym() {
        CreateCustomerRequest request = new CreateCustomerRequest(
                " Maria ", null, "Perez", "  ",
                " MARIA@Example.com ", "Calle 1", "809-555-1234", "do");
        when(customerRepository.existsByEmail("maria@example.com")).thenReturn(false);
        when(countryService.getDemonym("DO")).thenReturn("Dominican");

        CustomerResponse response = customerService.create(request);

        ArgumentCaptor<Customer> captor = ArgumentCaptor.forClass(Customer.class);
        verify(customerRepository).persist(captor.capture());
        Customer saved = captor.getValue();
        assertEquals("Maria", saved.getFirstName());
        assertNull(saved.getSecondLastName());
        assertEquals("maria@example.com", saved.getEmail());
        assertEquals("DO", saved.getCountryCode());
        assertEquals("Dominican", response.demonym());
    }

    @Test
    void create_throwsDuplicateEmail_whenEmailAlreadyExists() {
        CreateCustomerRequest request = new CreateCustomerRequest(
                "Maria", null, "Perez", null,
                "maria@example.com", "Calle 1", "809-555-1234", "DO");
        when(customerRepository.existsByEmail("maria@example.com")).thenReturn(true);

        assertThrows(DuplicateEmailException.class, () -> customerService.create(request));
        verify(customerRepository, never()).persist(any(Customer.class));
        verifyNoInteractions(countryService);
    }

    @Test
    void create_doesNotSaveCustomer_whenCountryIsInvalid() {
        CreateCustomerRequest request = new CreateCustomerRequest(
                "Maria", null, "Perez", null,
                "maria@example.com", "Calle 1", "809-555-1234", "XX");
        when(customerRepository.existsByEmail("maria@example.com")).thenReturn(false);
        when(countryService.getDemonym("XX")).thenThrow(new InvalidCountryException("XX"));

        assertThrows(InvalidCountryException.class, () -> customerService.create(request));
        verify(customerRepository, never()).persist(any(Customer.class));
    }

    // ---------- find ----------

    @Test
    void findAll_returnsAllCustomers() {
        when(customerRepository.listAll()).thenReturn(List.of(
                buildCustomer(1L, "maria@example.com", "DO", "Dominican"),
                buildCustomer(2L, "john@example.com", "US", "American")));

        List<CustomerResponse> result = customerService.findAll();

        assertEquals(2, result.size());
    }

    @Test
    void findByCountry_normalizesCountryCodeBeforeSearching() {
        when(customerRepository.findByCountryCode("DO")).thenReturn(List.of(
                buildCustomer(1L, "maria@example.com", "DO", "Dominican")));

        List<CustomerResponse> result = customerService.findByCountry(" do ");

        assertEquals(1, result.size());
        assertEquals("DO", result.get(0).countryCode());
    }

    @Test
    void findById_returnsCustomer_whenItExists() {
        when(customerRepository.findByIdOptional(1L)).thenReturn(Optional.of(
                buildCustomer(1L, "maria@example.com", "DO", "Dominican")));

        CustomerResponse result = customerService.findById(1L);

        assertEquals(1L, result.id());
        assertEquals("maria@example.com", result.email());
    }

    @Test
    void findById_throwsNotFound_whenCustomerDoesNotExist() {
        when(customerRepository.findByIdOptional(99L)).thenReturn(Optional.empty());

        assertThrows(CustomerNotFoundException.class, () -> customerService.findById(99L));
    }

    // ---------- update ----------

    @Test
    void update_changesOnlyProvidedFields() {
        Customer existing = buildCustomer(1L, "maria@example.com", "DO", "Dominican");
        when(customerRepository.findByIdOptional(1L)).thenReturn(Optional.of(existing));
        UpdateCustomerRequest request = new UpdateCustomerRequest(null, "Nueva Calle 2", null, null);

        CustomerResponse result = customerService.update(1L, request);

        assertEquals("Nueva Calle 2", result.address());
        assertEquals("maria@example.com", result.email());
        assertEquals("809-555-1234", result.phone());
        verifyNoInteractions(countryService);
    }

    @Test
    void update_recalculatesDemonym_whenCountryChanges() {
        Customer existing = buildCustomer(1L, "maria@example.com", "DO", "Dominican");
        when(customerRepository.findByIdOptional(1L)).thenReturn(Optional.of(existing));
        when(countryService.getDemonym("ES")).thenReturn("Spanish");
        UpdateCustomerRequest request = new UpdateCustomerRequest(null, null, null, "es");

        CustomerResponse result = customerService.update(1L, request);

        assertEquals("ES", result.countryCode());
        assertEquals("Spanish", result.demonym());
    }

    @Test
    void update_doesNotCallCountryService_whenCountryIsTheSame() {
        Customer existing = buildCustomer(1L, "maria@example.com", "DO", "Dominican");
        when(customerRepository.findByIdOptional(1L)).thenReturn(Optional.of(existing));
        UpdateCustomerRequest request = new UpdateCustomerRequest(null, null, null, "do");

        customerService.update(1L, request);

        verifyNoInteractions(countryService);
    }

    @Test
    void update_throwsDuplicateEmail_whenEmailBelongsToAnotherCustomer() {
        Customer existing = buildCustomer(1L, "maria@example.com", "DO", "Dominican");
        when(customerRepository.findByIdOptional(1L)).thenReturn(Optional.of(existing));
        when(customerRepository.existsByEmailAndIdNot("john@example.com", 1L)).thenReturn(true);
        UpdateCustomerRequest request = new UpdateCustomerRequest("John@Example.com", null, null, null);

        assertThrows(DuplicateEmailException.class, () -> customerService.update(1L, request));
        assertEquals("maria@example.com", existing.getEmail());
    }

    @Test
    void update_throwsNotFound_whenCustomerDoesNotExist() {
        when(customerRepository.findByIdOptional(99L)).thenReturn(Optional.empty());
        UpdateCustomerRequest request = new UpdateCustomerRequest(null, "Calle 3", null, null);

        assertThrows(CustomerNotFoundException.class, () -> customerService.update(99L, request));
    }

    // ---------- delete ----------

    @Test
    void delete_succeeds_whenCustomerExists() {
        when(customerRepository.deleteById(1L)).thenReturn(true);

        assertDoesNotThrow(() -> customerService.delete(1L));
    }

    @Test
    void delete_throwsNotFound_whenCustomerDoesNotExist() {
        when(customerRepository.deleteById(99L)).thenReturn(false);

        assertThrows(CustomerNotFoundException.class, () -> customerService.delete(99L));
    }

    // ---------- helpers ----------

    private Customer buildCustomer(Long id, String email, String countryCode, String demonym) {
        Customer customer = new Customer();
        customer.setId(id);
        customer.setFirstName("Maria");
        customer.setLastName("Perez");
        customer.setEmail(email);
        customer.setAddress("Calle 1");
        customer.setPhone("809-555-1234");
        customer.setCountryCode(countryCode);
        customer.setDemonym(demonym);
        return customer;
    }
}