package br.com.intelliform.core.avaliacao.adapter.out.persistence;

import br.com.intelliform.core.avaliacao.domain.Avaliacao;
import br.com.intelliform.core.avaliacao.domain.RespostasAvaliacao;
import br.com.intelliform.core.curso.domain.Nivel;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "avaliacao")
class AvaliacaoEntity {

    @Id
    private UUID id;
    @Column(name = "colaborador_id")
    private UUID colaboradorId;
    private String area;
    @Column(name = "anos_experiencia")
    private int anosExperiencia;
    @Column(name = "nota_teorica")
    private BigDecimal notaTeorica;
    @Column(name = "nota_pratica")
    private BigDecimal notaPratica;
    @Column(name = "cursos_concluidos")
    private int cursosConcluidos;
    private int autoavaliacao;
    @Enumerated(EnumType.STRING)
    private Nivel nivel;
    private BigDecimal confianca;
    @Column(name = "modelo_versao")
    private String modeloVersao;
    @Column(name = "criada_em")
    private Instant criadaEm;

    protected AvaliacaoEntity() {
    }

    static AvaliacaoEntity de(Avaliacao a) {
        AvaliacaoEntity e = new AvaliacaoEntity();
        var r = a.respostas();
        e.id = a.id();
        e.colaboradorId = a.colaboradorId();
        e.area = r.area();
        e.anosExperiencia = r.anosExperiencia();
        e.notaTeorica = BigDecimal.valueOf(r.notaTeorica());
        e.notaPratica = BigDecimal.valueOf(r.notaPratica());
        e.cursosConcluidos = r.cursosConcluidos();
        e.autoavaliacao = r.autoavaliacao();
        e.nivel = a.nivel();
        e.confianca = BigDecimal.valueOf(a.confianca());
        e.modeloVersao = a.modeloVersao();
        e.criadaEm = a.criadaEm();
        return e;
    }

    Avaliacao paraDominio() {
        var respostas = new RespostasAvaliacao(area, anosExperiencia, notaTeorica.doubleValue(),
                notaPratica.doubleValue(), cursosConcluidos, autoavaliacao);
        return new Avaliacao(id, colaboradorId, respostas, nivel, confianca.doubleValue(), modeloVersao, criadaEm);
    }
}
