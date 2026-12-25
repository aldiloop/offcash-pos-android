"""Entrypoint for production WSGI server behind a trusted HTTPS reverse proxy."""
import os
from offcash_sync import Service

os.umask(0o077)
application = Service(os.environ.get("OFFCASH_DB", "/data/offcash.sqlite3"))
