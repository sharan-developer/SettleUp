package com.settleup.repository;

import com.settleup.entity.Person;

public interface Users
  extends org.springframework.data.jpa.repository.JpaRepository<Person, Long>
{
  java.util.Optional<Person> findByEmail(String email);
}
