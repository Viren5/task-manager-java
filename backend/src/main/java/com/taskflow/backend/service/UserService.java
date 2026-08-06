package com.taskflow.backend.service;

import com.taskflow.backend.dto.request.UpdateProfileRequest;
import com.taskflow.backend.dto.request.UpdateUserRequest;
import com.taskflow.backend.dto.response.ApiResponse;
import com.taskflow.backend.dto.response.PaginationMeta;
import com.taskflow.backend.dto.response.UserResponse;
import com.taskflow.backend.exception.ResourceNotFoundException;
import com.taskflow.backend.model.Role;
import com.taskflow.backend.model.User;
import com.taskflow.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final MongoTemplate mongoTemplate;
    private final ActivityLogService activityLogService;

    public ApiResponse<List<UserResponse>> getUsers(String search, String role, int page, int limit) {
        Query query = new Query();

        if (search != null && !search.isBlank()) {
            Pattern pattern = Pattern.compile(Pattern.quote(search), Pattern.CASE_INSENSITIVE);
            query.addCriteria(new Criteria().orOperator(
                    Criteria.where("name").regex(pattern),
                    Criteria.where("email").regex(pattern)
            ));
        }
        if (role != null && !role.isBlank()) {
            query.addCriteria(Criteria.where("role").is(role.toLowerCase()));
        }

        long total = mongoTemplate.count(query, User.class);

        query.with(Sort.by(Sort.Direction.DESC, "createdAt"));
        query.with(PageRequest.of(Math.max(page - 1, 0), limit));

        List<UserResponse> users = mongoTemplate.find(query, User.class).stream()
                .map(UserResponse::from)
                .toList();

        PaginationMeta pagination = PaginationMeta.builder()
                .total(total)
                .page(page)
                .pages((int) Math.max(Math.ceil((double) total / limit), 1))
                .limit(limit)
                .build();

        return ApiResponse.ok(users, pagination);
    }

    public UserResponse getUser(String id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));
        return UserResponse.from(user);
    }

    public UserResponse updateProfile(User currentUser, UpdateProfileRequest request) {
        User user = userRepository.findById(currentUser.getId())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request.getName() != null) user.setName(request.getName());
        if (request.getBio() != null) user.setBio(request.getBio());
        if (request.getAvatar() != null) user.setAvatar(request.getAvatar());
        if (request.getPassword() != null && !request.getPassword().isBlank()) {
            user.setPassword(passwordEncoder.encode(request.getPassword()));
        }

        user = userRepository.save(user);

        activityLogService.log(user.getId(), "Updated profile", "user", user.getId(),
                user.getName() + " updated their profile");

        return UserResponse.from(user);
    }

    public UserResponse updateUser(User currentUser, String targetId, UpdateUserRequest request) {
        User user = userRepository.findById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        if (request.getRole() != null) user.setRole(Role.fromValue(request.getRole()));
        if (request.getIsActive() != null) user.setActive(request.getIsActive());
        if (request.getName() != null) user.setName(request.getName());

        user = userRepository.save(user);

        activityLogService.log(currentUser.getId(), "Updated user", "user", user.getId(),
                currentUser.getName() + " updated user " + user.getName());

        return UserResponse.from(user);
    }

    public void deleteUser(User currentUser, String targetId) {
        User user = userRepository.findById(targetId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        userRepository.deleteById(targetId);

        activityLogService.log(currentUser.getId(), "Deleted user", "user", targetId,
                currentUser.getName() + " deleted user " + user.getName());
    }
}
