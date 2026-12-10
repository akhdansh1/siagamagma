FROM python:3.12-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app ./app
# token_store ditulis di /app/data (mount volume supaya token bertahan saat container restart)
RUN mkdir -p /app/data
ENV TOKEN_STORE_PATH=/app/data/.token_store.json
RUN useradd -m appuser && chown -R appuser /app
USER appuser
EXPOSE 8000
# Kredensial diberikan lewat environment saat deploy, BUKAN di image
CMD ["uvicorn", "app.main:create_app", "--factory", "--host", "0.0.0.0", "--port", "8000", "--no-access-log"]
