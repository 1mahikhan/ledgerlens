FROM python:3.13-slim
WORKDIR /app
COPY requirements.txt .
RUN pip install --no-cache-dir -r requirements.txt
COPY app.py train.py make_demo_data.py ./
COPY data/ data/
# the model is trained while the image is built. it uses data/transactions.csv when you add one,
# otherwise made-up rows from make_demo_data.py, which are only good enough for a demo
RUN if [ -f data/transactions.csv ]; then python train.py; \
    else python make_demo_data.py && python train.py --data data/demo.csv; fi
EXPOSE 8000
# Render picks the port through $PORT, docker compose uses the default 8000
CMD ["sh", "-c", "uvicorn app:app --host 0.0.0.0 --port ${PORT:-8000}"]
