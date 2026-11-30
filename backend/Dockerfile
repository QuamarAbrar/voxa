FROM python:3.12-slim

ENV PYTHONDONTWRITEBYTECODE=1 \
    PYTHONUNBUFFERED=1 \
    VOXA_ENV=production

WORKDIR /app
RUN addgroup --system voxa && adduser --system --ingroup voxa voxa

COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt

COPY --chown=voxa:voxa . .
USER voxa

EXPOSE 8000
HEALTHCHECK --interval=30s --timeout=3s --start-period=10s --retries=3 \
  CMD python -c "import urllib.request; urllib.request.urlopen('http://127.0.0.1:8000/v1/health', timeout=2)" || exit 1

CMD ["uvicorn", "main:app", "--host", "0.0.0.0", "--port", "8000", "--workers", "2", "--timeout-keep-alive", "15"]
