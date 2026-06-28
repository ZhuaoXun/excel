FROM python:3.11-slim
WORKDIR /app

RUN apt-get update && apt-get install -y graphviz && rm -rf /var/lib/apt/lists/*

COPY pyproject.toml .
RUN pip install poetry && poetry config virtualenvs.create false && poetry install --no-dev

COPY src/ src/
COPY templates/ templates/
COPY static/ static/

EXPOSE 5000
CMD ["python", "-m", "formula_visualizer.web_ui", "--api-url", "http://backend:8080", "--port", "5000"]
