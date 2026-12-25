FROM python:3.12-slim
WORKDIR /srv/offcash
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt && groupadd --system offcash && useradd --system -g offcash offcash && mkdir /data && chown offcash:offcash /data
COPY offcash_sync.py wsgi.py ./
USER offcash
ENV OFFCASH_DB=/data/offcash.sqlite3 PYTHONUNBUFFERED=1
VOLUME ["/data"]
EXPOSE 8080
CMD ["gunicorn", "--bind", "0.0.0.0:8080", "--workers", "2", "--timeout", "30", "wsgi:application"]
