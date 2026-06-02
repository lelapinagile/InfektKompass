FROM node:18-alpine AS deps
WORKDIR /app

COPY nextjs/package.json nextjs/package-lock.json* ./
RUN npm ci


FROM node:18-alpine AS builder
WORKDIR /app

COPY --from=deps /app/node_modules ./node_modules

COPY nextjs/public ./public
COPY nextjs/. .

COPY nextjs/tsconfig.json ./

# Passed from docker-compose build args; baked into next build so rewrites resolve correctly
ARG BACKEND_INTERNAL_URL=http://aris-backend:8080
ENV BACKEND_INTERNAL_URL=$BACKEND_INTERNAL_URL

RUN npm run build


FROM node:18-alpine AS runner
WORKDIR /app

ENV NODE_ENV=production

RUN addgroup --system --gid 1001 nodejs
RUN adduser --system --uid 1001 nextjs

COPY --from=builder /app/public ./public
COPY --from=builder /app/.next ./.next
COPY --from=builder /app/node_modules ./node_modules
COPY --from=builder /app/package.json ./package.json
COPY --from=builder /app/next.config.ts ./next.config.ts

USER nextjs

EXPOSE 3000
CMD ["npm", "start"]
