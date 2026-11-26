-- Dados de exemplo para a demonstração (cursos usados também pelo RAG e pelo ML)
INSERT INTO curso (id, titulo, descricao, area, nivel, carga_horas, criado_em, atualizado_em) VALUES
 ('11111111-0000-0000-0000-000000000001', 'Lógica de Programação com Java', 'Fundamentos de algoritmos, variáveis, estruturas de controle e orientação a objetos em Java.', 'Programação', 'BASICO', 40, now(), now()),
 ('11111111-0000-0000-0000-000000000002', 'APIs REST com Spring Boot', 'Construção de APIs REST, validação, persistência com JPA e testes com JUnit.', 'Programação', 'INTERMEDIARIO', 32, now(), now()),
 ('11111111-0000-0000-0000-000000000003', 'Arquitetura de Microsserviços', 'Decomposição de domínios, API Gateway, mensageria com RabbitMQ e resiliência.', 'Programação', 'AVANCADO', 24, now(), now()),
 ('11111111-0000-0000-0000-000000000004', 'Introdução à Análise de Dados', 'Planilhas, SQL básico e visualização de indicadores.', 'Dados', 'BASICO', 20, now(), now()),
 ('11111111-0000-0000-0000-000000000005', 'Machine Learning com Python', 'Modelos supervisionados com scikit-learn, métricas e validação cruzada.', 'Dados', 'INTERMEDIARIO', 36, now(), now()),
 ('11111111-0000-0000-0000-000000000006', 'IA Generativa e RAG', 'LLMs, embeddings, bancos vetoriais e geração aumentada por recuperação.', 'Dados', 'AVANCADO', 24, now(), now()),
 ('11111111-0000-0000-0000-000000000007', 'Comunicação e Feedback', 'Comunicação assertiva, escuta ativa e como dar e receber feedback.', 'Liderança', 'BASICO', 12, now(), now()),
 ('11111111-0000-0000-0000-000000000008', 'Gestão de Equipes Ágeis', 'Papéis do Scrum, facilitação, métricas de fluxo e desenvolvimento de pessoas.', 'Liderança', 'INTERMEDIARIO', 20, now(), now()),
 ('11111111-0000-0000-0000-000000000009', 'Segurança da Informação e LGPD', 'Princípios da LGPD, classificação de dados pessoais e boas práticas de segurança.', 'Compliance', 'BASICO', 16, now(), now());

INSERT INTO colaborador (id, nome, email, cargo, departamento, anos_experiencia, criado_em, atualizado_em) VALUES
 ('22222222-0000-0000-0000-000000000001', 'Ana Souza', 'ana.souza@empresa.com', 'Desenvolvedora Júnior', 'Tecnologia', 1, now(), now()),
 ('22222222-0000-0000-0000-000000000002', 'Bruno Lima', 'bruno.lima@empresa.com', 'Desenvolvedor Pleno', 'Tecnologia', 4, now(), now()),
 ('22222222-0000-0000-0000-000000000003', 'Carla Mendes', 'carla.mendes@empresa.com', 'Analista de Dados', 'Dados', 3, now(), now()),
 ('22222222-0000-0000-0000-000000000004', 'Diego Rocha', 'diego.rocha@empresa.com', 'Coordenador de Projetos', 'PMO', 8, now(), now()),
 ('22222222-0000-0000-0000-000000000005', 'Elisa Martins', 'elisa.martins@empresa.com', 'Analista de RH', 'Pessoas', 2, now(), now());
