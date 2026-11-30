package com.example.AquaCheck_Backend.Repository;

import com.example.AquaCheck_Backend.Model.BitacoraPostInmersion;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BitacoraPostInmersionRepository extends JpaRepository<BitacoraPostInmersion, Long> {


    java.util.List<BitacoraPostInmersion> findByBuzoId(Long buzoId);

    java.util.List<BitacoraPostInmersion> findByBuzoIdIsNull();
}
