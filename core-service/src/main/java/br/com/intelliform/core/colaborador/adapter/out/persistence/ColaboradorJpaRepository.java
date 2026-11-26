package br.com.intelliform.core.colaborador.adapter.out.persistence;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface ColaboradorJpaRepository extends JpaRepository<ColaboradorEntity, UUID> {

    boolean existsByEmail(String email);

    Page<ColaboradorEntity> findByNomeContainingIgnoreCaseOrEmailContainingIgnoreCase(
            String nome, String email, Pageable pageable);
}
