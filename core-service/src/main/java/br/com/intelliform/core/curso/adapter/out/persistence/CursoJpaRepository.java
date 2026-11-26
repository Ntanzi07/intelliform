package br.com.intelliform.core.curso.adapter.out.persistence;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.UUID;

interface CursoJpaRepository extends JpaRepository<CursoEntity, UUID>, JpaSpecificationExecutor<CursoEntity> {

    boolean existsByTituloIgnoreCase(String titulo);
}
