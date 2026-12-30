FROM python:3.12-slim
WORKDIR /app

COPY requirements.lock.txt ./
RUN pip install --no-cache-dir -r requirements.lock.txt

COPY *.py ./
RUN useradd --system app
USER app

# моделът не е в образа - папка artifacts се закача само за четене (виж docker-compose.yml)
ENV HOST=0.0.0.0 PORT=8000 MODEL_DIR=/app/artifacts PYTHONUNBUFFERED=1
EXPOSE 8000
HEALTHCHECK --interval=10s --timeout=3s --start-period=20s --retries=5 \
    CMD ["python", "-c", "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/health', timeout=2)"]
CMD ["python", "app.py"]
