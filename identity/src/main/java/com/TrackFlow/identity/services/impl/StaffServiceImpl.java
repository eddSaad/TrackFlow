package com.TrackFlow.identity.services.impl;

import com.TrackFlow.identity.dtos.request.CreateStaffRequest;
import com.TrackFlow.identity.dtos.request.StaffFilter;
import com.TrackFlow.identity.dtos.request.UpdateStaffRequest;
import com.TrackFlow.identity.dtos.response.PageResponse;
import com.TrackFlow.identity.dtos.response.StaffResponse;
import com.TrackFlow.identity.entities.User;
import com.TrackFlow.identity.entities.enums.Role;
import com.TrackFlow.identity.exceptions.exceptions.CinAlreadyExistsException;
import com.TrackFlow.identity.exceptions.exceptions.EmailAlreadyExistsException;
import com.TrackFlow.identity.exceptions.exceptions.InvalidStaffDataException;
import com.TrackFlow.identity.exceptions.exceptions.StaffConflictException;
import com.TrackFlow.identity.exceptions.exceptions.StaffNotFoundException;
import com.TrackFlow.identity.repositories.UserRepository;
import com.TrackFlow.identity.services.StaffService;
import com.TrackFlow.identity.services.impl.StaffAssignmentResolver.StaffAssignment;
import com.TrackFlow.identity.services.sender.AccountMailSender;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class StaffServiceImpl implements StaffService {

    private static final Set<Role> EMPLOYEE_ROLES = EnumSet.of(Role.AGENT, Role.DISPATCHER, Role.DELIVERY_PERSON);
    private static final Set<Role> STAFF_ROLES =
            EnumSet.of(Role.ADMIN, Role.AGENT, Role.DISPATCHER, Role.DELIVERY_PERSON);

    private final UserRepository userRepository;
    private final StaffAssignmentResolver assignmentResolver;
    private final AccountMailSender accountMailSender;
    private final PasswordEncoder passwordEncoder;

    @Override
    @Transactional(readOnly = true)
    public PageResponse<StaffResponse> search(StaffFilter filter, int page, int size) {
        Page<User> users = userRepository.findAll(toSpecification(filter),
                PageRequest.of(page, size, Sort.by("lastName", "firstName", "id")));
        return PageResponse.from(users.map(StaffResponse::from));
    }

    @Override
    @Transactional(readOnly = true)
    public StaffResponse get(UUID id) {
        return StaffResponse.from(find(id));
    }

    // Not transactional: the account must be committed before the invitation leaves
    @Override
    public StaffResponse create(CreateStaffRequest request) {
        if (!EMPLOYEE_ROLES.contains(request.role())) {
            throw new InvalidStaffDataException("role must be one of " + EMPLOYEE_ROLES);
        }
        if (userRepository.existsByEmail(request.email())) {
            throw new EmailAlreadyExistsException("Email already exists");
        }
        if (userRepository.existsByIdTypeAndIdNumber(request.idType(), request.idNumber())) {
            throw new CinAlreadyExistsException("ID number already exists");
        }
        StaffAssignment assignment = assignmentResolver.resolve(
                request.role(), request.agencyId(), request.cityCode(), request.driverType());

        User user = userRepository.save(newEmployee(request, assignment));
        log.info("Staff account created: {} with role {}", user.getId(), user.getRole());
        accountMailSender.sendInvitationInBackground(user);
        return StaffResponse.from(user);
    }

    @Override
    @Transactional
    public StaffResponse update(UUID id, UpdateStaffRequest request) {
        User user = find(id);
        StaffAssignment assignment = assignmentResolver.resolve(
                user.getRole(), request.agencyId(), request.cityCode(), request.driverType());

        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setPhoneNumber(request.phone());
        assign(user, assignment);
        log.info("Staff account updated: {}", id);
        return StaffResponse.from(user);
    }

    @Override
    @Transactional
    public StaffResponse setActive(UUID id, boolean active, UUID adminId) {
        User user = find(id);
        if (!active && id.equals(adminId)) {
            throw new StaffConflictException("An admin cannot deactivate himself");
        }
        user.setEnabled(active);
        log.info("Staff account {} active: {}", id, active);
        return StaffResponse.from(user);
    }

    @Override
    public void sendInvitation(UUID id) {
        User user = find(id);
        if (user.isActivated()) {
            throw new StaffConflictException("Account is already activated");
        }
        if (!user.isEnabled()) {
            throw new StaffConflictException("Account is disabled");
        }
        accountMailSender.sendInvitation(user);
    }

    private User find(UUID id) {
        return userRepository.findByIdAndRoleIn(id, STAFF_ROLES).orElseThrow(StaffNotFoundException::new);
    }

    private User newEmployee(CreateStaffRequest request, StaffAssignment assignment) {
        User user = new User();
        user.setFirstName(request.firstName());
        user.setLastName(request.lastName());
        user.setIdType(request.idType());
        user.setIdNumber(request.idNumber());
        user.setEmail(request.email());
        user.setPhoneNumber(request.phone());
        user.setRole(request.role());
        // Nobody knows this password: the employee chooses his own to activate the account
        user.setPassword(passwordEncoder.encode(UUID.randomUUID().toString()));
        user.setActivated(false);
        assign(user, assignment);
        return user;
    }

    private void assign(User user, StaffAssignment assignment) {
        user.setAgencyId(assignment.agencyId());
        user.setCityCode(assignment.cityCode());
        user.setDriverType(assignment.driverType());
    }

    private Specification<User> toSpecification(StaffFilter filter) {
        List<Specification<User>> filters = new ArrayList<>();
        filters.add((user, query, builder) -> user.get("role").in(STAFF_ROLES));
        addFilter(filters, "role", filter.role());
        addFilter(filters, "agencyId", filter.agencyId());
        addFilter(filters, "cityCode", filter.cityCode());
        addFilter(filters, "enabled", filter.active());
        return Specification.allOf(filters);
    }

    private void addFilter(List<Specification<User>> filters, String field, Object value) {
        if (value != null) {
            filters.add((user, query, builder) -> builder.equal(user.get(field), value));
        }
    }
}
