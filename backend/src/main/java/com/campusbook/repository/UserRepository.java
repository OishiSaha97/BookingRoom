package com.campusbook.repository;

import com.campusbook.entity.Role;
import com.campusbook.entity.User;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.data.mongodb.repository.Query;

public interface UserRepository extends MongoRepository<User, String> {

    Optional<User> findByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByRole(Role role);

    @Query("{ $or: [ { 'email': { $regex: ?0, $options: 'i' } }, { 'full_name': { $regex: ?0, $options: 'i' } } ] }")
    Page<User> searchByEmailOrName(String searchRegex, Pageable pageable);
}
