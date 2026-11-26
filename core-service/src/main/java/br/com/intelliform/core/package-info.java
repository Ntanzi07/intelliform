/**
 * core-service — arquitetura hexagonal (ports and adapters).
 *
 * <p>Cada módulo de negócio (colaborador, curso, training, recommendation) segue a mesma estrutura:
 *
 * <pre>
 * modulo/
 *   domain/                 regras de negócio puras, sem Spring nem JPA
 *   application/
 *     port/in/              casos de uso que o mundo externo pode chamar (interfaces)
 *     port/out/             o que o domínio precisa do mundo externo (repositório, fila, outro serviço)
 *     service/              implementação dos casos de uso
 *   adapter/
 *     in/web/               controllers REST (chamam port/in)
 *     out/persistence/      JPA (implementa port/out)
 *     out/messaging/        RabbitMQ (implementa port/out)
 *     out/client/           chamadas REST a outros serviços (implementa port/out)
 * </pre>
 *
 * <p>A dependência aponta sempre para dentro: adapter → application → domain.
 * Trocar o banco, a fila ou o serviço de IA muda só um adapter.
 */
package br.com.intelliform.core;
