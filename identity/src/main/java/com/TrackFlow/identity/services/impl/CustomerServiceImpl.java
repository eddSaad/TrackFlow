package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.dtos.entities.CustomerDTO;
import com.TrackFlow.identity.dtos.request.CustomerSearchRequest;
import com.TrackFlow.identity.dtos.response.CustomerResponse;
import com.TrackFlow.identity.dtos.response.CustomerSearchResponse;
import com.TrackFlow.identity.entities.Customer;
import com.TrackFlow.identity.exceptions.exceptions.CustomerNameMismatchException;
import com.TrackFlow.identity.exceptions.exceptions.CustomerNotFoundException;
import com.TrackFlow.identity.repositories.CustomerRepository;
import com.TrackFlow.identity.services.CustomerService;
import com.TrackFlow.identity.utils.Names;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.resilience.annotation.Retryable;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('AGENT')")
public class CustomerServiceImpl implements CustomerService {

    private final CustomerRepository customerRepository;

    @Override
    @Transactional(readOnly = true)
    public CustomerSearchResponse search(CustomerSearchRequest request) {
        return customerRepository.findByIdTypeAndIdNumber(request.idType(), request.idNumber())
                .map(CustomerSearchResponse::from)
                .orElseThrow(CustomerNotFoundException::new);
    }

    // Two simultaneous requests can both try to create the customer: the second try finds the one of the other request
    @Override
    @Transactional
    @Retryable(includes = DataIntegrityViolationException.class, maxRetries = 1, delay = 50)
    public CustomerResponse findOrCreateCustomer(CustomerDTO customerDTO) {
        Customer customer = customerRepository
                .findByIdTypeAndIdNumber(customerDTO.idType(), customerDTO.idNumber())
                .map(known -> updateContact(known, customerDTO))
                .orElseGet(() -> create(customerDTO));
        return CustomerResponse.from(customer);
    }

    private Customer updateContact(Customer customer, CustomerDTO customerDTO) {
        if (!Names.areSame(customer.getFirstName(), customerDTO.firstName())
                || !Names.areSame(customer.getLastName(), customerDTO.lastName())) {
            throw new CustomerNameMismatchException();
        }
        customer.setPhone(customerDTO.phone());
        if (customerDTO.email() != null) {
            customer.setEmail(customerDTO.email());
        }
        return customer;
    }

    private Customer create(CustomerDTO customerDTO) {
        Customer customer = new Customer();
        customer.setIdType(customerDTO.idType());
        customer.setIdNumber(customerDTO.idNumber());
        customer.setFirstName(customerDTO.firstName());
        customer.setLastName(customerDTO.lastName());
        customer.setPhone(customerDTO.phone());
        customer.setEmail(customerDTO.email());

        Customer saved = customerRepository.save(customer);
        log.info("Customer created: {}", saved.getId());
        return saved;
    }
}
