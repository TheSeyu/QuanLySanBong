package com.example.demo.Repository;

import com.example.demo.Entity.SanBong;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SanBongRepository extends JpaRepository<SanBong, Long> {}