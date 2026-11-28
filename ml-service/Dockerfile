FROM python:3.12-slim
WORKDIR /app
ENV PYTHONDONTWRITEBYTECODE=1 PYTHONUNBUFFERED=1
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY . .
# Treina o modelo no build: o serviço sobe com ele pronto em memória (RF02 / RNF01)
RUN python -m app.classification.train
# Os testes rodam no build: se falharem, a imagem não é gerada
RUN python -m pytest -q
EXPOSE 8000
# Vários processos para atender 300 usuários simultâneos (RNF01)
CMD ["sh", "-c", "uvicorn app.main:app --host 0.0.0.0 --port 8000 --workers ${ML_WORKERS:-4}"]
