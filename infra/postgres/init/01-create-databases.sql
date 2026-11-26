-- Um banco lógico por serviço (cada serviço é dono dos seus dados).
CREATE DATABASE core_db;
CREATE DATABASE agent_db;
CREATE DATABASE rag_db;

\connect rag_db
CREATE EXTENSION IF NOT EXISTS vector;
