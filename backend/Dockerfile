FROM node:22-bookworm-slim

ENV NODE_ENV=production
WORKDIR /app

COPY package.json ./
RUN apt-get update \
    && apt-get install -y --no-install-recommends poppler-utils tesseract-ocr tesseract-ocr-fas tesseract-ocr-eng \
    && rm -rf /var/lib/apt/lists/* \
    && npm install --omit=dev --no-audit --no-fund \
    && tesseract --list-langs | grep -Fx fas \
    && tesseract --list-langs | grep -Fx eng \
    && mkdir -p /var/lib/fattahrah/pdfs \
    && chown -R node:node /app /var/lib/fattahrah

COPY --chown=node:node src ./src
COPY --chown=node:node migrations ./migrations

USER node
ENV PDF_STORAGE_DIR=/var/lib/fattahrah/pdfs
EXPOSE 8080
VOLUME ["/var/lib/fattahrah/pdfs"]

HEALTHCHECK --interval=30s --timeout=5s --start-period=20s --retries=3 \
  CMD node -e "fetch('http://127.0.0.1:8080/health').then(r=>process.exit(r.ok?0:1)).catch(()=>process.exit(1))"

CMD ["npm", "start"]
