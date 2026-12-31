FROM node:22-alpine

RUN apk add --no-cache ffmpeg python3 py3-pip && \
    pip3 install --no-cache-dir --break-system-packages yt-dlp

WORKDIR /app
COPY package.json ./
RUN npm install --production
COPY server.js validators.js ./

RUN mkdir -p /app/downloads && chown -R node:node /app
USER node

EXPOSE 8787
CMD ["node", "server.js"]
