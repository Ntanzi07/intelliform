package br.com.intelliform.agent.adapter.out.persistence;

import br.com.intelliform.agent.adapter.out.persistence.Entidades.AuditoriaEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.UUID;

interface AuditoriaJpa extends JpaRepository<AuditoriaEntity, UUID> {
}
