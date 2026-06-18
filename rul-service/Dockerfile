FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1

WORKDIR /app

RUN pip install --no-cache-dir poetry==2.1.3
COPY pyproject.toml README.md ./
COPY src ./src
RUN poetry config virtualenvs.create false \
    && poetry install --only main --no-interaction --no-ansi

CMD ["uvicorn", "rul_service.main:app", "--host", "0.0.0.0", "--port", "8080"]
