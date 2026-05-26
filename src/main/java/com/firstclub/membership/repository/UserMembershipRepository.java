package com.firstclub.membership.repository;

import com.firstclub.membership.domain.entity.UserMembership;
import com.firstclub.membership.domain.enumeration.MembershipStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import jakarta.persistence.LockModeType;
import java.util.Optional;

@Repository
public interface UserMembershipRepository extends JpaRepository<UserMembership, Long> {

    Optional<UserMembership> findByUser_Id(Long userId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT um FROM UserMembership um WHERE um.user.id = :userId")
    Optional<UserMembership> findByUserIdForUpdate(@Param("userId") Long userId);
}